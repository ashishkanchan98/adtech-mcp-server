package com.adtech.mcp.server.registry;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Defines all tools this MCP server exposes.
 * Each ToolDefinition is returned to the MCP client via GET /mcp/tools.
 * The client converts these into LLM function declarations.
 */
@Component
public class ToolRegistry {

    public List<ToolDefinition> getAllToolDefinitions() {
        return List.of(
            // Campaign
            new ToolDefinition("getCampaignStatus",
                "Fetch live status of a campaign: active/paused state, budget remaining, bid settings, audience size, and flight dates.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string","description":"The campaign ID"},"advertiserId":{"type":"string","description":"Advertiser ID (optional, for scope)"}},"required":["campaignId"]}
                """.strip()),
            new ToolDefinition("getCampaignFrequencySettings",
                "Returns frequency cap configuration at campaign and line item level.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"}},"required":["campaignId"]}
                """.strip()),
            new ToolDefinition("getHourlySpendCurve",
                "Returns hourly spend breakdown over last N days to diagnose pacing issues.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"},"days":{"type":"integer","description":"Number of days to look back (default 3)"}},"required":["campaignId"]}
                """.strip()),
            new ToolDefinition("getPacingSettings",
                "Returns pacing mode (ASAP, Even, Ahead) and daily budget settings for a campaign.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"}},"required":["campaignId"]}
                """.strip()),
            new ToolDefinition("getPerformanceMetrics",
                "Returns ROAS, CTR, CPC, impressions, conversions for a campaign over a date range.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"},"dateRange":{"type":"string","description":"e.g. '7d', '14d', '30d'"}},"required":["campaignId","dateRange"]}
                """.strip()),
            // Segment
            new ToolDefinition("getSegmentStatus",
                "Returns processing state, size, and match rate of an audience segment.",
                """
                {"type":"object","properties":{"segmentId":{"type":"string"}},"required":["segmentId"]}
                """.strip()),
            new ToolDefinition("getSegmentUploadLog",
                "Returns parse errors and rejection reasons from the last segment upload.",
                """
                {"type":"object","properties":{"segmentId":{"type":"string"}},"required":["segmentId"]}
                """.strip()),
            // Creative
            new ToolDefinition("getCreativeStatus",
                "Returns creative review status, rejection reason code, and policy violation details.",
                """
                {"type":"object","properties":{"creativeId":{"type":"string"}},"required":["creativeId"]}
                """.strip()),
            new ToolDefinition("getCreativeAsset",
                "Returns creative metadata: dimensions, format, file size, click URL, declared attributes.",
                """
                {"type":"object","properties":{"creativeId":{"type":"string"}},"required":["creativeId"]}
                """.strip()),
            // Pixel / Attribution
            new ToolDefinition("getPixelFireLog",
                "Returns pixel firing events: timestamps, user agents, IP ranges, event types.",
                """
                {"type":"object","properties":{"pixelId":{"type":"string"},"hours":{"type":"integer","description":"Look-back window in hours"}},"required":["pixelId"]}
                """.strip()),
            new ToolDefinition("getAttributionWindowSettings",
                "Returns click-through and view-through attribution window settings for a campaign.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"}},"required":["campaignId"]}
                """.strip()),
            new ToolDefinition("getConversionMatchRate",
                "Returns cookie/device ID match rate for attribution — key for diagnosing ITP/cookieless issues.",
                """
                {"type":"object","properties":{"pixelId":{"type":"string"}},"required":["pixelId"]}
                """.strip()),
            // Brand Safety
            new ToolDefinition("getBrandSafetySettings",
                "Returns brand safety tier, blocklists, and third-party verification vendor settings for a line item.",
                """
                {"type":"object","properties":{"lineItemId":{"type":"string"}},"required":["lineItemId"]}
                """.strip()),
            new ToolDefinition("getPlacementReport",
                "Returns top domains and apps where ads served, with IVT rates and brand safety flags.",
                """
                {"type":"object","properties":{"lineItemId":{"type":"string"},"days":{"type":"integer"}},"required":["lineItemId"]}
                """.strip()),
            // PMP Deals
            new ToolDefinition("getDealStatus",
                "Returns PMP deal sync state between DSP and SSP, including activation status.",
                """
                {"type":"object","properties":{"dealId":{"type":"string"}},"required":["dealId"]}
                """.strip()),
            new ToolDefinition("getDealBidStream",
                "Returns bid request/response counts for a PMP deal over a time window.",
                """
                {"type":"object","properties":{"dealId":{"type":"string"},"hours":{"type":"integer"}},"required":["dealId"]}
                """.strip()),
            new ToolDefinition("getSeatMapping",
                "Returns buyer seat ID configured on a deal and the DSP's registered seat ID — critical for diagnosing zero-bid-request issues.",
                """
                {"type":"object","properties":{"dealId":{"type":"string"}},"required":["dealId"]}
                """.strip()),
            // IVT / Fraud
            new ToolDefinition("getClickLog",
                "Returns click events with IP addresses, user agents, device IDs for fraud analysis.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"},"hours":{"type":"integer"}},"required":["campaignId"]}
                """.strip()),
            new ToolDefinition("getIVTReport",
                "Calls IAS or DoubleVerify API to classify traffic as SIVT/GIVT and return fraud scores by domain.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"},"vendor":{"type":"string","enum":["IAS","DOUBLEVERIFY"]}},"required":["campaignId"]}
                """.strip()),
            // Reporting Discrepancy
            new ToolDefinition("getDSPImpressionReport",
                "Returns impression counts from the DSP reporting API for a campaign and date range.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"},"startDate":{"type":"string"},"endDate":{"type":"string"}},"required":["campaignId","startDate","endDate"]}
                """.strip()),
            new ToolDefinition("getGAMReport",
                "Queries Google Ad Manager API for impression/click data on a matching line item.",
                """
                {"type":"object","properties":{"lineItemId":{"type":"string"},"startDate":{"type":"string"},"endDate":{"type":"string"}},"required":["lineItemId","startDate","endDate"]}
                """.strip()),
            new ToolDefinition("getDiscrepancyLog",
                "Returns historical DSP vs third-party impression discrepancy percentages for a campaign.",
                """
                {"type":"object","properties":{"campaignId":{"type":"string"}},"required":["campaignId"]}
                """.strip()),
            // Knowledge Base
            new ToolDefinition("searchKnowledgeBase",
                "Searches the AdTech support knowledge base for troubleshooting guides, policy docs, and how-to articles.",
                """
                {"type":"object","properties":{"query":{"type":"string","description":"Natural language search query"},"maxResults":{"type":"integer","description":"Max docs to return (default 3)"}},"required":["query"]}
                """.strip())
        );
    }

    public record ToolDefinition(String name, String description, String parametersSchema) {}
}
