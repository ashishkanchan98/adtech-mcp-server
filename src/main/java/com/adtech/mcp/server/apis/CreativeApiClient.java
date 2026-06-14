package com.adtech.mcp.server.apis;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Component
public class CreativeApiClient {

    public Map<String, Object> getStatus(String creativeId) {
        return Map.of(
            "creativeId",         creativeId,
            "reviewStatus",       "DISAPPROVED",
            "rejectionReasonCode","POLICY_VIOLATION",
            "policyViolation",    "LANDING_PAGE_NOT_ACCESSIBLE",
            "detail",             "Click URL returned HTTP 404 during review crawl",
            "lastReviewed",       "2024-06-04T09:15:00Z",
            "resubmitEligible",   true
        );
    }

    public Map<String, Object> getAsset(String creativeId) {
        return Map.of(
            "creativeId",          creativeId,
            "format",              "DISPLAY",
            "dimensions",          "300x250",
            "fileSizeKb",          "148",
            "clickUrl",            "https://landing.example.com/offer-404",
            "declaredAttributes",  List.of("HTTPS", "SSL_COMPLIANT"),
            "mimeType",            "image/jpeg"
        );
    }
}
