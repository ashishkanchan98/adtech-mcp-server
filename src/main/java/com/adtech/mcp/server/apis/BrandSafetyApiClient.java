package com.adtech.mcp.server.apis;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class BrandSafetyApiClient {

    public Map<String, Object> getSettings(String lineItemId) {
        return Map.of(
            "lineItemId",           lineItemId,
            "brandSafetyTier",      "STANDARD",
            "verificationVendor",   "IAS",
            "blocklistDomains",     List.of("example-spam.com", "clickfarm.net"),
            "contentCategories",    List.of("ADULT", "VIOLENCE", "HATE_SPEECH"),
            "viewabilityThreshold", "50%"
        );
    }

    public Map<String, Object> getPlacementReport(String lineItemId, int days) {
        return Map.of(
            "lineItemId",    lineItemId,
            "days",          days,
            "topDomains",    List.of(
                Map.of("domain", "news.example.com", "impressions", "45200", "ivtRate", "2.1%", "brandSafeFlag", false),
                Map.of("domain", "sport.example.com", "impressions", "38100", "ivtRate", "1.8%", "brandSafeFlag", false),
                Map.of("domain", "traffic-exchange.xyz", "impressions", "12400", "ivtRate", "41%", "brandSafeFlag", true)
            ),
            "overallIvtRate", "4.3%"
        );
    }
}
