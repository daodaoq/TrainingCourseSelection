package cn.xuetu.knowledge.infrastructure;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.entity.KnowledgeDocument;
import cn.xuetu.knowledge.mapper.KnowledgeMapper;
import cn.xuetu.knowledge.service.EmbeddingService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Vector operations deliberately run outside database transactions. */
@Component
public class KnowledgeVectorIndex {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeVectorIndex.class);
    private final KnowledgeMapper documents;
    private final EmbeddingService embeddings;
    private final QdrantStore store;
    private final AtomicBoolean rebuilding = new AtomicBoolean();
    private volatile boolean ready;
    private volatile long retryAfterMillis;

    public KnowledgeVectorIndex(
            KnowledgeMapper documents, EmbeddingService embeddings, QdrantStore store) {
        this.documents = documents;
        this.embeddings = embeddings;
        this.store = store;
    }

    public boolean ready() {
        return ready;
    }

    @Scheduled(initialDelay = 1000, fixedDelay = 30000)
    public void warmUp() {
        if (!ready) {
            try {
                ensureReady();
            } catch (ApiException exception) {
                log.debug("Knowledge index is waiting for recovery");
            }
        }
    }

    private void ensureReady() {
        if (ready) {
            return;
        }
        if (System.currentTimeMillis() < retryAfterMillis
                || !rebuilding.compareAndSet(false, true)) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "知识库索引正在恢复，请稍后重试");
        }
        try {
            if (!ready) {
                store.ensure();
                rebuildPublished();
                ready = true;
            }
        } catch (RuntimeException exception) {
            throw unavailable(exception);
        } finally {
            rebuilding.set(false);
        }
    }

    private void rebuildPublished() {
        long cursor = 0;
        while (true) {
            var batch =
                    documents.selectList(
                            new QueryWrapper<KnowledgeDocument>()
                                    .eq("index_state", KnowledgeDocument.READY)
                                    .gt("id", cursor)
                                    .orderByAsc("id")
                                    .last("LIMIT 25"));
            if (batch.isEmpty()) {
                return;
            }

            // Fetch every expected chunk fingerprint in bounded Qdrant batches.
            List<String> ids = new ArrayList<>();
            Map<Long, List<String>> expected = new HashMap<>();
            for (KnowledgeDocument document : batch) {
                List<String> pointIds = pointIds(document);
                expected.put(document.id, pointIds);
                ids.addAll(pointIds);
            }
            Map<String, String> existing = new HashMap<>();
            for (int start = 0; start < ids.size(); start += 128) {
                existing.putAll(
                        store.fingerprints(ids.subList(start, Math.min(start + 128, ids.size()))));
            }
            for (KnowledgeDocument document : batch) {
                String fingerprint = fingerprint(document);
                boolean complete =
                        expected.get(document.id).stream()
                                .allMatch(id -> fingerprint.equals(existing.get(id)));
                if (!complete) {
                    index(document);
                    KnowledgeDocument current = documents.selectById(document.id);
                    if (current == null || !KnowledgeDocument.READY.equals(current.indexState)) {
                        store.remove(document.id);
                    }
                }
            }
            cursor = batch.get(batch.size() - 1).id;
        }
    }

    public void put(KnowledgeDocument document) {
        ensureReady();
        try {
            index(document);
        } catch (RuntimeException exception) {
            throw unavailable(exception);
        }
    }

    public List<Map<String, Object>> search(long owner, String query, int limit) {
        ensureReady();
        try {
            return store.search(embeddings.embed(query), owner, limit);
        } catch (RuntimeException exception) {
            throw unavailable(exception);
        }
    }

    public void remove(long id) {
        store.remove(id);
    }

    private void index(KnowledgeDocument document) {
        var chunks = TextChunker.split(document.body);
        String fingerprint = fingerprint(document);
        var vectors = embeddings.embedAll(chunks);
        List<Map<String, Object>> points = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            points.add(
                    Map.of(
                            "id",
                            pointId(document.id, i),
                            "vector",
                            vectors.get(i),
                            "payload",
                            Map.of(
                                    "documentId",
                                    document.id,
                                    "ownerId",
                                    document.ownerId,
                                    "chunk",
                                    i + 1,
                                    "text",
                                    chunks.get(i),
                                    "fingerprint",
                                    fingerprint)));
        }
        for (int i = 0; i < points.size(); i += 64) {
            store.upsert(points.subList(i, Math.min(i + 64, points.size())));
        }
    }

    private List<String> pointIds(KnowledgeDocument document) {
        int count = TextChunker.split(document.body).size();
        List<String> ids = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ids.add(pointId(document.id, i));
        }
        return ids;
    }

    private String fingerprint(KnowledgeDocument document) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(document.body.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String pointId(long id, int index) {
        return UUID.nameUUIDFromBytes((id + ":" + index).getBytes(StandardCharsets.UTF_8))
                .toString();
    }

    private ApiException unavailable(RuntimeException exception) {
        log.warn("Knowledge vector operation failed: {}", exception.getClass().getSimpleName());
        retryAfterMillis = System.currentTimeMillis() + 30000;
        ready = false;
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE, "知识库向量服务暂不可用，请检查 Qdrant 与 Embedding 配置");
    }
}
