package cn.xuetu.knowledge.infrastructure;

import cn.xuetu.knowledge.service.EmbeddingService;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class QdrantStore {
    private final RestClient client;
    private final EmbeddingService embeddings;

    public QdrantStore(
            @Value("${app.qdrant-url}") String url,
            @Value("${app.qdrant-api-key}") String key,
            EmbeddingService embeddings) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(4));
        factory.setReadTimeout(Duration.ofSeconds(15));
        var builder = RestClient.builder().baseUrl(url).requestFactory(factory);
        if (!key.isBlank()) {
            builder.defaultHeader("api-key", key);
        }
        this.client = builder.build();
        this.embeddings = embeddings;
    }

    private String path() {
        return "/collections/" + embeddings.collection();
    }

    public void ensure() {
        try {
            client.get().uri(path()).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            client.put()
                    .uri(path())
                    .body(
                            Map.of(
                                    "vectors",
                                    Map.of("size", embeddings.dimensions(), "distance", "Cosine")))
                    .retrieve()
                    .toBodilessEntity();
        }
    }

    public void upsert(List<Map<String, Object>> points) {
        client.put()
                .uri(path() + "/points?wait=true")
                .body(Map.of("points", points))
                .retrieve()
                .toBodilessEntity();
    }

    public Map<String, String> fingerprints(List<String> ids) {
        Map<String, Object> response =
                client.post()
                        .uri(path() + "/points")
                        .body(
                                Map.of(
                                        "ids",
                                        ids,
                                        "with_payload",
                                        List.of("fingerprint"),
                                        "with_vector",
                                        false))
                        .retrieve()
                        .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        Map<String, String> result = new HashMap<>();
        if (response != null && response.get("result") instanceof List<?> points) {
            for (Object value : points) {
                if (value instanceof Map<?, ?> point
                        && point.get("payload") instanceof Map<?, ?> payload
                        && payload.get("fingerprint") instanceof String fingerprint) {
                    result.put(String.valueOf(point.get("id")), fingerprint);
                }
            }
        }
        return result;
    }

    public void remove(long documentId) {
        try {
            client.post()
                    .uri(path() + "/points/delete?wait=true")
                    .body(
                            Map.of(
                                    "filter",
                                    Map.of("must", List.of(match("documentId", documentId)))))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            // A missing collection contains no points to remove.
        }
    }

    private Map<String, Object> match(String key, long value) {
        return Map.of("key", key, "match", Map.of("value", value));
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> search(float[] vector, long owner, int limit) {
        var body =
                Map.of(
                        "vector",
                        vector,
                        "limit",
                        limit,
                        "with_payload",
                        true,
                        "filter",
                        Map.of("should", List.of(match("ownerId", 0), match("ownerId", owner))));
        Map<String, Object> response =
                client.post()
                        .uri(path() + "/points/search")
                        .body(body)
                        .retrieve()
                        .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        if (response == null) {
            return List.of();
        }
        return (List<Map<String, Object>>) response.getOrDefault("result", List.of());
    }
}
