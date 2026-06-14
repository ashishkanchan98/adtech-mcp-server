package com.adtech.mcp.server.executor;

import com.adtech.mcp.server.apis.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Routes a tool name + args from the MCP client to the appropriate API client.
 * This is the server-side dispatcher; the MCP client calls POST /mcp/tools/{toolName}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ToolDispatcher {

    private final CampaignApiClient campaignApi;
    private final SegmentApiClient segmentApi;
    private final CreativeApiClient creativeApi;
    private final PixelApiClient pixelApi;
    private final BrandSafetyApiClient brandSafetyApi;
    private final DealApiClient dealApi;
    private final FraudApiClient fraudApi;
    private final ReportingApiClient reportingApi;
    private final KnowledgeBaseClient knowledgeBase;

    public Map<String, Object> dispatch(String toolName, Map<String, Object> args) {
        log.info("Dispatching tool={} args={}", toolName, args);

        return switch (toolName) {

            // Campaign
            case "getCampaignStatus" ->
                    campaignApi.getCampaignStatus(str(args, "campaignId"));
            case "getCampaignFrequencySettings" ->
                    campaignApi.getFrequencySettings(str(args, "campaignId"));
            case "getHourlySpendCurve" ->
                    campaignApi.getHourlySpendCurve(str(args, "campaignId"), intVal(args, "days", 3));
            case "getPacingSettings" ->
                    campaignApi.getPacingSettings(str(args, "campaignId"));
            case "getPerformanceMetrics" ->
                    campaignApi.getPerformanceMetrics(str(args, "campaignId"), str(args, "dateRange"));

            // Segment
            case "getSegmentStatus" ->
                    segmentApi.getSegmentStatus(str(args, "segmentId"));
            case "getSegmentUploadLog" ->
                    segmentApi.getUploadLog(str(args, "segmentId"));

            // Creative
            case "getCreativeStatus" ->
                    creativeApi.getStatus(str(args, "creativeId"));
            case "getCreativeAsset" ->
                    creativeApi.getAsset(str(args, "creativeId"));

            // Pixel / Attribution
            case "getPixelFireLog" ->
                    pixelApi.getFireLog(str(args, "pixelId"), intVal(args, "hours", 24));
            case "getAttributionWindowSettings" ->
                    pixelApi.getAttributionWindow(str(args, "campaignId"));
            case "getConversionMatchRate" ->
                    pixelApi.getMatchRate(str(args, "pixelId"));

            // Brand Safety
            case "getBrandSafetySettings" ->
                    brandSafetyApi.getSettings(str(args, "lineItemId"));
            case "getPlacementReport" ->
                    brandSafetyApi.getPlacementReport(str(args, "lineItemId"), intVal(args, "days", 7));

            // PMP Deals
            case "getDealStatus" ->
                    dealApi.getDealStatus(str(args, "dealId"));
            case "getDealBidStream" ->
                    dealApi.getBidStream(str(args, "dealId"), intVal(args, "hours", 6));
            case "getSeatMapping" ->
                    dealApi.getSeatMapping(str(args, "dealId"));

            // IVT / Fraud
            case "getClickLog" ->
                    fraudApi.getClickLog(str(args, "campaignId"), intVal(args, "hours", 48));
            case "getIVTReport" ->
                    fraudApi.getIVTReport(str(args, "campaignId"), strOrDefault(args, "vendor", "IAS"));

            // Reporting
            case "getDSPImpressionReport" ->
                    reportingApi.getDSPReport(str(args, "campaignId"), str(args, "startDate"), str(args, "endDate"));
            case "getGAMReport" ->
                    reportingApi.getGAMReport(str(args, "lineItemId"), str(args, "startDate"), str(args, "endDate"));
            case "getDiscrepancyLog" ->
                    reportingApi.getDiscrepancyLog(str(args, "campaignId"));

            // Knowledge Base
            case "searchKnowledgeBase" ->
                    knowledgeBase.search(str(args, "query"), intVal(args, "maxResults", 3));

            default -> {
                log.warn("Unknown tool requested: {}", toolName);
                yield Map.of("error", "Unknown tool: " + toolName);
            }
        };
    }

    private String str(Map<String, Object> args, String key) {
        Object v = args.get(key);
        return v != null ? v.toString() : null;
    }

    private String strOrDefault(Map<String, Object> args, String key, String def) {
        Object v = args.get(key);
        return v != null ? v.toString() : def;
    }

    private int intVal(Map<String, Object> args, String key, int def) {
        Object v = args.get(key);
        if (v instanceof Number n) return n.intValue();
        return def;
    }
}
