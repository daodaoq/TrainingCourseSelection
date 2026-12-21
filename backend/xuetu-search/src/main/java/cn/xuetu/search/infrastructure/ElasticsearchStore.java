package cn.xuetu.search.infrastructure;

import cn.xuetu.search.dto.IndexDocument;
import cn.xuetu.search.dto.SearchHit;
import cn.xuetu.search.dto.SearchResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Component
public class ElasticsearchStore {
    private static final ParameterizedTypeReference<Map<String, Object>> RESPONSE =
            new ParameterizedTypeReference<>() {};
    private final RestClient client;
    private final ObjectMapper json;

    public ElasticsearchStore(@Value("${app.search.url}") String url, ObjectMapper json) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.json = json;
    }

    public boolean healthy() {
        try {
            client.get().uri("/_cluster/health").retrieve().toBodilessEntity();
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public void ensure(String index, Map<String, Object> properties) {
        try {
            client.head().uri("/{index}", index).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            client.put()
                    .uri("/{index}", index)
                    .body(
                            Map.of(
                                    "settings",
                                            Map.of("number_of_shards", 1, "number_of_replicas", 0),
                                    "mappings", Map.of("dynamic", false, "properties", properties)))
                    .retrieve()
                    .toBodilessEntity();
        }
    }

    public void put(String index, IndexDocument document) {
        client.put()
                .uri("/{index}/_doc/{id}?refresh=wait_for", index, document.id())
                .body(document.fields())
                .retrieve()
                .toBodilessEntity();
    }

    public void delete(String index, String id) {
        try {
            client.delete()
                    .uri("/{index}/_doc/{id}?refresh=wait_for", index, id)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            // A replayed delete must be harmless.
        }
    }

    public void deleteMatching(String index, Map<String, Object> query) {
        client.post()
                .uri("/{index}/_delete_by_query?refresh=true&conflicts=proceed", index)
                .body(Map.of("query", query))
                .retrieve()
                .toBodilessEntity();
    }

    public void bulk(String index, List<IndexDocument> documents) {
        for (int start = 0; start < documents.size(); start += 200) {
            var batch = documents.subList(start, Math.min(documents.size(), start + 200));
            StringBuilder ndjson = new StringBuilder();
            for (IndexDocument document : batch) {
                ndjson.append(
                                json.writeValueAsString(
                                        Map.of("index", Map.of("_id", document.id()))))
                        .append('\n');
                ndjson.append(json.writeValueAsString(document.fields())).append('\n');
            }
            Map<String, Object> result =
                    client.post()
                            .uri("/{index}/_bulk", index)
                            .contentType(MediaType.parseMediaType("application/x-ndjson"))
                            .body(ndjson.toString().getBytes(StandardCharsets.UTF_8))
                            .retrieve()
                            .body(RESPONSE);
            if (result == null || Boolean.TRUE.equals(result.get("errors"))) {
                throw new IllegalStateException(
                        "Elasticsearch bulk indexing rejected a document in "
                                + index
                                + ": "
                                + bulkError(result));
            }
        }
    }

    private String bulkError(Map<String, Object> result) {
        if (result != null && result.get("items") instanceof List<?> items) {
            for (Object value : items) {
                if (value instanceof Map<?, ?> item) {
                    for (Object operation : item.values()) {
                        if (operation instanceof Map<?, ?> entry
                                && entry.get("error") instanceof Map<?, ?> error) {
                            return String.valueOf(error.get("type"));
                        }
                    }
                }
            }
        }
        return "No item details";
    }

    public void refresh(String index) {
        client.post().uri("/{index}/_refresh", index).retrieve().toBodilessEntity();
    }

    public long count(String index) {
        Map<String, Object> result =
                client.get().uri("/{index}/_count", index).retrieve().body(RESPONSE);
        return result == null ? 0 : ((Number) result.get("count")).longValue();
    }

    @SuppressWarnings("unchecked")
    public SearchResponse search(String index, Map<String, Object> body) {
        var response =
                client.post().uri("/{index}/_search", index).body(body).retrieve().body(RESPONSE);
        if (response == null || !(response.get("hits") instanceof Map<?, ?> root)) {
            throw new IllegalStateException("Missing Elasticsearch search result");
        }
        long total = ((Number) ((Map<?, ?>) root.get("total")).get("value")).longValue();
        List<SearchHit> hits = new ArrayList<>();
        for (Object entry : (List<?>) root.get("hits")) {
            Map<String, Object> hit = (Map<String, Object>) entry;
            double score = hit.get("_score") instanceof Number value ? value.doubleValue() : 0;
            hits.add(new SearchHit((Map<String, Object>) hit.get("_source"), score));
        }
        return new SearchResponse(total, hits);
    }
}
