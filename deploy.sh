#!/bin/bash
# ============================================================
#  adtech-mcp-server — GCP Build & Deploy Script
#  Run from the adtech-mcp-server/ directory.
# ============================================================
set -e

# ── Config ──────────────────────────────────────────────────
REGION="${REGION:-us-central1}"
SERVICE="adtech-mcp-server"
KB_DATASTORE_ID="${KB_DATASTORE_ID:-adtech-kb}"

# ── Validate ────────────────────────────────────────────────
export PROJECT_ID=$(gcloud config get-value project 2>/dev/null)
if [ -z "$PROJECT_ID" ]; then
  echo "ERROR: No active GCP project. Run: gcloud config set project YOUR_PROJECT_ID"
  exit 1
fi
echo ""
echo "============================================"
echo "  adtech-mcp-server  →  GCP Deploy"
echo "  Project : $PROJECT_ID"
echo "  Region  : $REGION"
echo "  Service : $SERVICE"
echo "============================================"
echo ""

# ── Step 1: Enable required APIs ───────────────────────────
echo "[1/4] Enabling APIs..."
gcloud services enable \
  run.googleapis.com \
  cloudbuild.googleapis.com \
  containerregistry.googleapis.com \
  discoveryengine.googleapis.com \
  --quiet

# ── Step 2: Build + push via Cloud Build ───────────────────
echo "[2/4] Building image via Cloud Build..."
gcloud builds submit \
  --config cloudbuild.yaml \
  --substitutions "_REGION=$REGION,_KB_DATASTORE_ID=$KB_DATASTORE_ID" \
  --timeout=20m \
  .

# ── Step 3: Verify deployment ──────────────────────────────
echo "[3/4] Verifying deployment..."
SERVER_URL=$(gcloud run services describe "$SERVICE" \
  --region "$REGION" \
  --format "value(status.url)" 2>/dev/null || echo "")

if [ -z "$SERVER_URL" ]; then
  echo "ERROR: Service URL not found. Check Cloud Build logs."
  exit 1
fi

echo "[4/4] Health check..."
sleep 3
HEALTH=$(curl -sf "$SERVER_URL/mcp/health" 2>/dev/null || echo '{"status":"DOWN"}')
echo "  Health: $HEALTH"

TOOL_COUNT=$(curl -sf "$SERVER_URL/mcp/tools" 2>/dev/null | python3 -c "import sys,json; d=json.load(sys.stdin); print(len(d))" 2>/dev/null || echo "?")
echo "  Tools registered: $TOOL_COUNT"

echo ""
echo "============================================"
echo "  MCP Server is LIVE"
echo "  URL: $SERVER_URL"
echo ""
echo "  Save this URL — needed for adtech-mcp-client deploy:"
echo "  export MCP_SERVER_URL=$SERVER_URL"
echo "============================================"
echo ""
