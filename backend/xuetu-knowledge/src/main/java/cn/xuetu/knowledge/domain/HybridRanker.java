package cn.xuetu.knowledge.domain;

import cn.xuetu.knowledge.dto.KnowledgeHit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reciprocal rank fusion avoids comparing incompatible BM25 and cosine similarity scales. */
public final class HybridRanker {
    private static final int K = 60;

    private HybridRanker() {}

    public static Result rank(List<KnowledgeHit> vectors, List<KnowledgeHit> keywords, int limit) {
        Map<String, KnowledgeHit> candidates = new LinkedHashMap<>();
        Map<String, Double> scores = new HashMap<>();
        merge(vectors, candidates, scores);
        merge(keywords, candidates, scores);

        List<KnowledgeHit> ranked =
                candidates.entrySet().stream()
                        .sorted(
                                Comparator.comparingDouble(
                                                (Map.Entry<String, KnowledgeHit> entry) ->
                                                        scores.get(entry.getKey()))
                                        .reversed())
                        .limit(limit)
                        .map(
                                entry -> {
                                    var hit = entry.getValue();
                                    double normalized = scores.get(entry.getKey()) * (K + 1) / 2.0;
                                    return new KnowledgeHit(
                                            hit.documentId(),
                                            hit.title(),
                                            hit.source(),
                                            hit.chunk(),
                                            Math.round(normalized * 10000.0) / 10000.0,
                                            hit.text());
                                })
                        .toList();
        return new Result(ranked, candidates.size());
    }

    private static void merge(
            List<KnowledgeHit> source,
            Map<String, KnowledgeHit> candidates,
            Map<String, Double> scores) {
        var seen = new java.util.HashSet<String>();
        for (int i = 0; i < source.size(); i++) {
            var hit = source.get(i);
            String key = hit.documentId() + ":" + hit.chunk();
            if (seen.add(key)) {
                candidates.putIfAbsent(key, hit);
                scores.merge(key, 1.0 / (K + i + 1), Double::sum);
            }
        }
    }

    public record Result(List<KnowledgeHit> hits, int uniqueCandidates) {}
}
