package com.adtech.mcp.server.apis;

import com.google.cloud.discoveryengine.v1.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * KnowledgeBaseClient — wraps Vertex AI Search (Discovery Engine).
 * Called when the MCP client requests the "searchKnowledgeBase" tool.
 *
 * Setup: create datastore "adtech-kb" using the setup-kb.sh script from
 * the adtech-support-poc reference project, then set env vars:
 *   PROJECT_ID=your-gcp-project
 *   KB_DATASTORE_ID=adtech-kb
 */
@Slf4j
@Component
public class KnowledgeBaseClient {

    @Value("${gcp.project-id}")
    private String projectId;

    @Value("${gcp.knowledge-base.datastore-id}")
    private String datastoreId;

    @Value("${gcp.knowledge-base.serving-config}")
    private String servingConfig;

    public Map<String, Object> search(String query, int maxResults) {
        log.info("KB search: query='{}' maxResults={}", query, maxResults);

        try (SearchServiceClient client = SearchServiceClient.create()) {

            ServingConfigName servingConfigName =
                ServingConfigName.ofProjectLocationDataStoreServingConfigName(
                    projectId, "global", datastoreId, servingConfig);

            SearchRequest request = SearchRequest.newBuilder()
                .setServingConfig(servingConfigName.toString())
                .setQuery(query)
                .setPageSize(maxResults)
                .setContentSearchSpec(
                    SearchRequest.ContentSearchSpec.newBuilder()
                        .setSnippetSpec(SearchRequest.ContentSearchSpec.SnippetSpec.newBuilder()
                            .setReturnSnippet(true).setMaxSnippetCount(2).build())
                        .setSummarySpec(SearchRequest.ContentSearchSpec.SummarySpec.newBuilder()
                            .setIncludeCitations(true)
                            .setSummaryResultCount(maxResults)
                            .setIgnoreAdversarialQuery(true)
                            .build())
                        .build())
                .build();

            SearchServiceClient.SearchPagedResponse response = client.search(request);

            List<Map<String, Object>> results = new ArrayList<>();
            for (SearchResponse.SearchResult result : response.getPage().getValues()) {
                results.add(Map.of(
                    "id",      result.getId(),
                    "title",   getStructField(result, "title"),
                    "snippet", getStructField(result, "snippets"),
                    "link",    getStructField(result, "link")
                ));
            }

            String summary = "";
            if (response.getPage().getResponse().hasSummary()) {
                summary = response.getPage().getResponse().getSummary().getSummaryText();
            }

            log.info("KB search returned {} results", results.size());
            return Map.of("query", query, "count", results.size(), "summary", summary, "results", results);

        } catch (Exception e) {
            log.error("Vertex AI Search failed for query='{}': {}", query, e.getMessage());
            return Map.of("error", "Knowledge base unavailable: " + e.getMessage(),
                          "query", query, "count", 0, "results", List.of());
        }
    }

    private String getStructField(SearchResponse.SearchResult result, String field) {
        try {
            com.google.protobuf.Value val =
                result.getDocument().getDerivedStructData()
                      .getFieldsOrDefault(field, com.google.protobuf.Value.getDefaultInstance());
            if (val.hasListValue() && val.getListValue().getValuesCount() > 0) {
                StringBuilder sb = new StringBuilder();
                for (com.google.protobuf.Value v : val.getListValue().getValuesList()) {
                    if (v.hasStructValue()) {
                        sb.append(v.getStructValue()
                            .getFieldsOrDefault("snippet", com.google.protobuf.Value.getDefaultInstance())
                            .getStringValue()).append(" ");
                    } else {
                        sb.append(v.getStringValue()).append(" ");
                    }
                }
                return sb.toString().trim();
            }
            return val.getStringValue();
        } catch (Exception e) {
            return "";
        }
    }
}
