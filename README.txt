=========================================================
  adtech-mcp-server  —  Build & Deploy Guide
=========================================================

WHAT THIS SERVICE DOES
  Exposes 23 AdTech tools as REST endpoints so any AI agent
  (the MCP client) can discover and call them via HTTP.

  GET  /mcp/tools              — returns tool registry (23 tools)
  POST /mcp/tools/{toolName}   — executes a tool with given args
  GET  /mcp/health             — health check

  No AI logic. No database. Pure tool-provider service.
  Deploy this FIRST before adtech-mcp-client.

=========================================================
  PREREQUISITES
=========================================================

1. gcloud CLI installed and authenticated
   gcloud auth login
   gcloud auth application-default login
   gcloud config set project YOUR_PROJECT_ID

2. Billing linked to your GCP project
   gcloud billing accounts list
   gcloud billing projects link YOUR_PROJECT_ID --billing-account=XXXXXXXX

=========================================================
  OPTION A — One-command deploy (recommended)
=========================================================

  cd adtech-mcp-server
  chmod +x deploy.sh
  ./deploy.sh

  What it does:
  1. Enables Cloud Run, Cloud Build, Container Registry APIs
  2. Submits to Cloud Build: Maven compile → Docker build → GCR push → Cloud Run deploy
  3. Prints the live URL and verifies /mcp/health

  At the end it prints:
    export MCP_SERVER_URL=https://adtech-mcp-server-XXXX.run.app
  Save this — needed for the client deploy.

=========================================================
  OPTION B — Manual step-by-step
=========================================================

  export PROJECT_ID=$(gcloud config get project)

  # Enable APIs
  gcloud services enable \
    run.googleapis.com \
    cloudbuild.googleapis.com \
    containerregistry.googleapis.com \
    discoveryengine.googleapis.com

  # Build + push + deploy via Cloud Build
  gcloud builds submit \
    --config cloudbuild.yaml \
    --timeout=20m \
    .

  # Get the live URL
  export MCP_SERVER_URL=$(gcloud run services describe adtech-mcp-server \
    --region us-central1 --format "value(status.url)")
  echo $MCP_SERVER_URL

=========================================================
  TEST THE DEPLOYED SERVICE
=========================================================

  # Health check
  curl $MCP_SERVER_URL/mcp/health

  # List all available tools (returns 23 tool definitions)
  curl $MCP_SERVER_URL/mcp/tools | python3 -m json.tool

  # Execute a tool manually
  curl -X POST "$MCP_SERVER_URL/mcp/tools/getCampaignStatus" \
    -H "Content-Type: application/json" \
    -d '{"campaignId":"CMP-4491"}' | python3 -m json.tool

  # Another tool
  curl -X POST "$MCP_SERVER_URL/mcp/tools/getDealBidStream" \
    -H "Content-Type: application/json" \
    -d '{"dealId":"DEAL-7723","hours":6}' | python3 -m json.tool

=========================================================
  KNOWLEDGE BASE (OPTIONAL)
=========================================================

  The searchKnowledgeBase tool calls Vertex AI Search.
  All other 22 tools work without it.

  To set up KB (uses docs from the reference project):
    export PROJECT_ID=$(gcloud config get project)
    cp ../adtech-support-poc/setup-kb.sh .
    cp -r ../adtech-support-poc/kb-docs .
    chmod +x setup-kb.sh && ./setup-kb.sh
  Wait ~10 minutes for ingestion, then redeploy.

=========================================================
  ENVIRONMENT VARIABLES
=========================================================

  Variable           | Required | Default    | Description
  -------------------|----------|------------|----------------------------
  PROJECT_ID         | for KB   | (Cloud Run)| GCP project ID
  KB_DATASTORE_ID    | for KB   | adtech-kb  | Vertex AI Search datastore
  PORT               | no       | 8081 local | Injected automatically by Cloud Run

=========================================================
  COST MANAGEMENT
=========================================================

  # Scale to zero (no cost when idle)
  gcloud run services update adtech-mcp-server \
    --region us-central1 --min-instances 0

  # Delete service entirely
  gcloud run services delete adtech-mcp-server --region us-central1

=========================================================
  LOCAL RUN
=========================================================

  cd adtech-mcp-server
  mvn clean package -DskipTests
  java -jar target/adtech-mcp-server-1.0.0.jar
  # Runs on http://localhost:8081
  # Test: curl http://localhost:8081/mcp/tools

=========================================================
  HOW THE MCP CLIENT COMMUNICATES WITH THIS SERVER
=========================================================

  This server receives exactly two types of HTTP request
  from adtech-mcp-client. It knows nothing about AI or
  conversations — it only answers these two calls.

  -------------------------------------------------------
  REQUEST TYPE 1 — Tool Discovery
  -------------------------------------------------------

  When:    Once at the start of every user support query.
  Who:     McpServerClient.fetchTools()  in the client.
  What:    Returns all tool definitions so the client can
           tell Groq/Llama which tools are available.

  GET /mcp/tools
  Response (JSON array, 23 items):
  [
    {
      "name": "getCampaignStatus",
      "description": "Fetch live status of a campaign...",
      "parametersSchema": "{\"type\":\"object\",
                            \"properties\":{
                              \"campaignId\":{\"type\":\"string\"}
                            },\"required\":[\"campaignId\"]}"
    },
    {
      "name": "getCreativeStatus",
      "description": "Returns creative review status...",
      "parametersSchema": "..."
    },
    ... 21 more tools ...
  ]

  Server code path:
    McpController.java:22  getTools()
      -> ToolRegistry.getAllToolDefinitions()
      -> returns List<ToolDefinition> (name + description + schema)

  -------------------------------------------------------
  REQUEST TYPE 2 — Tool Execution
  -------------------------------------------------------

  When:    Each time the LLM decides to call a tool.
           Multiple tools per LLM round fire in parallel.
  Who:     McpServerClient.executeTool()  in the client
           (annotated @Async — runs concurrently).
  What:    Executes one specific tool with the args the
           LLM extracted from the user query.

  POST /mcp/tools/{toolName}
  Body:    JSON object with args from the LLM.
  Response: JSON object — raw data from the mock API client.

  Example — campaign status check:
    POST /mcp/tools/getCampaignStatus
    Body:     { "campaignId": "CMP-4491" }
    Response: { "status": "PAUSED",
                "budgetRemaining": "$0.00",
                "bidFloor": "$1.20",
                "currentBid": "$0.95",
                "issues": ["Budget exhausted", "Bid below floor"] }

  Example — deal bid stream:
    POST /mcp/tools/getDealBidStream
    Body:     { "dealId": "DEAL-7723", "hours": 6 }
    Response: { "bidRequestsReceived": "0",
                "note": "Zero bid requests — seat ID mismatch" }

  Server code path:
    McpController.java:34  executeTool(toolName, args)
      -> ToolDispatcher.dispatch(toolName, args)
      -> switch(toolName) -> correct ApiClient method
      -> returns Map<String,Object>
      -> serialized to JSON response

  -------------------------------------------------------
  TOOL ROUTING MAP (ToolDispatcher.java)
  -------------------------------------------------------

  Tool name                    ->  API Client method
  -----------------------------|---------------------------
  getCampaignStatus            ->  CampaignApiClient.getCampaignStatus()
  getCampaignFrequencySettings ->  CampaignApiClient.getFrequencySettings()
  getHourlySpendCurve          ->  CampaignApiClient.getHourlySpendCurve()
  getPacingSettings            ->  CampaignApiClient.getPacingSettings()
  getPerformanceMetrics        ->  CampaignApiClient.getPerformanceMetrics()
  getSegmentStatus             ->  SegmentApiClient.getSegmentStatus()
  getSegmentUploadLog          ->  SegmentApiClient.getUploadLog()
  getCreativeStatus            ->  CreativeApiClient.getStatus()
  getCreativeAsset             ->  CreativeApiClient.getAsset()
  getPixelFireLog              ->  PixelApiClient.getFireLog()
  getAttributionWindowSettings ->  PixelApiClient.getAttributionWindow()
  getConversionMatchRate       ->  PixelApiClient.getMatchRate()
  getBrandSafetySettings       ->  BrandSafetyApiClient.getSettings()
  getPlacementReport           ->  BrandSafetyApiClient.getPlacementReport()
  getDealStatus                ->  DealApiClient.getDealStatus()
  getDealBidStream             ->  DealApiClient.getBidStream()
  getSeatMapping               ->  DealApiClient.getSeatMapping()
  getClickLog                  ->  FraudApiClient.getClickLog()
  getIVTReport                 ->  FraudApiClient.getIVTReport()
  getDSPImpressionReport       ->  ReportingApiClient.getDSPReport()
  getGAMReport                 ->  ReportingApiClient.getGAMReport()
  getDiscrepancyLog            ->  ReportingApiClient.getDiscrepancyLog()
  searchKnowledgeBase          ->  KnowledgeBaseClient.search()

  -------------------------------------------------------
  WHAT THIS SERVER DOES NOT DO
  -------------------------------------------------------

  - Does NOT know which user submitted the query
  - Does NOT know what the LLM said or decided
  - Does NOT store any state or history
  - Does NOT call Groq or any LLM
  - Does NOT validate whether the tool call makes sense
  - Just receives (toolName, args) -> returns data. That's it.
