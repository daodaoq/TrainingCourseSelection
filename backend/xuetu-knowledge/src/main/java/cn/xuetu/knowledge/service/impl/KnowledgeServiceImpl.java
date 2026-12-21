package cn.xuetu.knowledge.service.impl;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.dto.KnowledgeChunkView;
import cn.xuetu.knowledge.dto.KnowledgeDocumentView;
import cn.xuetu.knowledge.dto.KnowledgeHit;
import cn.xuetu.knowledge.dto.KnowledgeSearch;
import cn.xuetu.knowledge.dto.KnowledgeStatus;
import cn.xuetu.knowledge.entity.KnowledgeDocument;
import cn.xuetu.knowledge.infrastructure.QdrantStore;
import cn.xuetu.knowledge.infrastructure.TextChunker;
import cn.xuetu.knowledge.mapper.KnowledgeMapper;
import cn.xuetu.knowledge.service.EmbeddingService;
import cn.xuetu.knowledge.service.KnowledgeService;
import cn.xuetu.knowledge.service.SearchAudit;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KnowledgeServiceImpl implements KnowledgeService {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);
    private final KnowledgeMapper documents;
    private final EmbeddingService embeddings;
    private final QdrantStore store;
    private final SearchAudit audit;
    private volatile boolean ready;

    public KnowledgeServiceImpl(
            KnowledgeMapper documents,
            EmbeddingService embeddings,
            QdrantStore store,
            SearchAudit audit) {
        this.documents = documents;
        this.embeddings = embeddings;
        this.store = store;
        this.audit = audit;
    }

    @Bean
    ApplicationRunner initializeKnowledge() {
        return args -> {
            try {
                ensureIndex();
            } catch (Exception e) {
                log.warn(
                        "Knowledge index unavailable; will retry on retrieval: {}",
                        e.getClass().getSimpleName());
            }
        };
    }

    private synchronized void ensureIndex() {
        if (ready) return;
        store.ensure();
        for (var d : documents.selectList(null)) indexIfNeeded(d);
        ready = true;
    }

    private String fingerprint(KnowledgeDocument d) {
        try {
            return HexFormat.of()
                    .formatHex(
                            java.security.MessageDigest.getInstance("SHA-256")
                                    .digest(d.body.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private String pointId(long id, int index) {
        return UUID.nameUUIDFromBytes((id + ":" + index).getBytes(StandardCharsets.UTF_8))
                .toString();
    }

    private void indexIfNeeded(KnowledgeDocument d) {
        var pieces = TextChunker.split(d.body);
        if (pieces.isEmpty()) return;
        String fingerprint = fingerprint(d);
        if (store.hasFingerprint(pointId(d.id, 0), fingerprint)
                && store.hasFingerprint(pointId(d.id, pieces.size() - 1), fingerprint)) return;
        index(d);
    }

    private void index(KnowledgeDocument d) {
        var chunks = TextChunker.split(d.body);
        String fingerprint = fingerprint(d);
        var vectors = embeddings.embedAll(chunks);
        List<Map<String, Object>> points = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            points.add(
                    Map.of(
                            "id",
                            pointId(d.id, i),
                            "vector",
                            vectors.get(i),
                            "payload",
                            Map.of(
                                    "documentId",
                                    d.id,
                                    "ownerId",
                                    d.ownerId,
                                    "chunk",
                                    i + 1,
                                    "text",
                                    chunks.get(i),
                                    "fingerprint",
                                    fingerprint)));
        }
        for (int i = 0; i < points.size(); i += 64)
            store.upsert(points.subList(i, Math.min(i + 64, points.size())));
    }

    @Override
    public List<KnowledgeDocumentView> docs(long owner) {
        return documents
                .selectList(
                        new QueryWrapper<KnowledgeDocument>()
                                .in("owner_id", 0, owner)
                                .orderByAsc("owner_id", "id"))
                .stream()
                .map(this::view)
                .toList();
    }

    private KnowledgeDocumentView view(KnowledgeDocument d) {
        return new KnowledgeDocumentView(
                d.id,
                d.title,
                d.source,
                d.body,
                d.ownerId == 0,
                TextChunker.split(d.body).size(),
                d.createdAt);
    }

    @Override
    public KnowledgeStatus status(long owner) {
        var list = docs(owner);
        return new KnowledgeStatus(
                embeddings.mode(),
                embeddings.collection(),
                ready,
                list.size(),
                list.stream().mapToInt(KnowledgeDocumentView::chunks).sum());
    }

    @Transactional
    @Override
    public KnowledgeDocumentView add(long owner, String title, String source, String body) {
        try {
            ensureIndex();
            KnowledgeDocument d = new KnowledgeDocument();
            d.ownerId = owner;
            d.title = title.strip();
            d.source = source == null || source.isBlank() ? "个人导入" : source.strip();
            d.body = body.strip();
            d.createdAt = LocalDateTime.now();
            documents.insert(d);
            index(d);
            return view(d);
        } catch (Exception e) {
            throw unavailable(e);
        }
    }

    @Transactional
    @Override
    public void delete(long owner, long id) {
        var d = documents.selectById(id);
        if (d == null || d.ownerId != owner) throw ApiException.missing("个人文档不存在");
        try {
            ensureIndex();
            store.remove(id);
            documents.deleteById(id);
        } catch (Exception e) {
            throw unavailable(e);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public KnowledgeSearch search(long owner, String query, int limit) {
        long started = System.nanoTime();
        try {
            ensureIndex();
            limit = Math.max(1, Math.min(limit, 8));
            var raw = store.search(embeddings.embed(query), owner, limit + 3);
            List<KnowledgeHit> hits = new ArrayList<>();
            for (Map<String, Object> point : raw) {
                Map<String, Object> p = (Map<String, Object>) point.get("payload");
                long id = ((Number) p.get("documentId")).longValue();
                var d = documents.selectById(id);
                double score = ((Number) point.get("score")).doubleValue();
                if (d == null || (d.ownerId != 0 && d.ownerId != owner) || score < 0.04) continue;
                hits.add(
                        new KnowledgeHit(
                                id,
                                d.title,
                                d.source,
                                ((Number) p.get("chunk")).intValue(),
                                Math.round(score * 10000.0) / 10000.0,
                                (String) p.get("text")));
                if (hits.size() >= limit) break;
            }
            audit.record(
                    owner,
                    query,
                    embeddings.mode(),
                    hits.size(),
                    (System.nanoTime() - started) / 1_000_000,
                    true);
            return new KnowledgeSearch(embeddings.mode(), hits);
        } catch (Exception e) {
            audit.record(
                    owner,
                    query,
                    embeddings.mode(),
                    0,
                    (System.nanoTime() - started) / 1_000_000,
                    false);
            throw unavailable(e);
        }
    }

    private ApiException unavailable(Exception e) {
        log.warn("Knowledge vector operation failed: {}", e.getClass().getSimpleName());
        ready = false;
        return new ApiException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "知识库向量服务暂不可用，请检查 Qdrant 与 Embedding 配置");
    }

    @Override
    public List<KnowledgeChunkView> chunks(long owner, long documentId) {
        KnowledgeDocument d = documents.selectById(documentId);
        if (d == null || (d.ownerId != 0 && d.ownerId != owner))
            throw ApiException.missing("知识文档不存在");
        var pieces = TextChunker.split(d.body);
        List<KnowledgeChunkView> result = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++)
            result.add(new KnowledgeChunkView(i + 1, pieces.get(i).length(), pieces.get(i)));
        return result;
    }

    @Override
    public KnowledgeDocumentView reindex(long owner, long documentId) {
        KnowledgeDocument d = documents.selectById(documentId);
        if (d == null || d.ownerId != owner) throw ApiException.missing("文档不存在或不可修改");
        try {
            ensureIndex();
            index(d);
            return view(d);
        } catch (Exception e) {
            throw unavailable(e);
        }
    }
}
