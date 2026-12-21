package cn.xuetu.knowledge.infrastructure;

import cn.xuetu.knowledge.service.EmbeddingService;
import java.time.Duration;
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
        if (!key.isBlank()) builder.defaultHeader("api-key", key);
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

    public boolean hasFingerprint(String pointId, String fingerprint) {
        try {
            Map<String, Object> result =
                    client.get()
                            .uri(path() + "/points/" + pointId)
                            .retrieve()
                            .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (result == null
                    || !(result.get("result") instanceof Map<?, ?> point)
                    || !(point.get("payload") instanceof Map<?, ?> payload)) return false;
            return fingerprint.equals(payload.get("fingerprint"));
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        }
    }

    public void remove(long documentId) {
        client.post()
                .uri(path() + "/points/delete?wait=true")
                .body(Map.of("filter", Map.of("must", List.of(match("documentId", documentId)))))
                .retrieve()
                .toBodilessEntity();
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
        if (response == null) return List.of();
        return (List<Map<String, Object>>) response.getOrDefault("result", List.of());
    }
}
