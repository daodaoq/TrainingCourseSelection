package cn.xuetu.knowledge.service.impl;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.domain.HybridRanker;
import cn.xuetu.knowledge.dto.KnowledgeChunkView;
import cn.xuetu.knowledge.dto.KnowledgeDocumentView;
import cn.xuetu.knowledge.dto.KnowledgeHit;
import cn.xuetu.knowledge.dto.KnowledgeSearch;
import cn.xuetu.knowledge.dto.KnowledgeStatus;
import cn.xuetu.knowledge.dto.RetrievalTrace;
import cn.xuetu.knowledge.entity.KnowledgeDocument;
import cn.xuetu.knowledge.infrastructure.KnowledgeDocumentLifecycle;
import cn.xuetu.knowledge.infrastructure.KnowledgeVectorIndex;
import cn.xuetu.knowledge.infrastructure.TextChunker;
import cn.xuetu.knowledge.job.KnowledgeIndexCleanup;
import cn.xuetu.knowledge.mapper.KnowledgeMapper;
import cn.xuetu.knowledge.service.EmbeddingService;
import cn.xuetu.knowledge.service.KnowledgeLexicalSearch;
import cn.xuetu.knowledge.service.KnowledgeService;
import cn.xuetu.knowledge.service.SearchAudit;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class KnowledgeServiceImpl implements KnowledgeService {
    private final KnowledgeMapper documents;
    private final KnowledgeDocumentLifecycle lifecycle;
    private final KnowledgeVectorIndex index;
    private final KnowledgeIndexCleanup cleanup;
    private final EmbeddingService embeddings;
    private final SearchAudit audit;
    private final Optional<KnowledgeLexicalSearch> lexical;

    public KnowledgeServiceImpl(
            KnowledgeMapper documents,
            KnowledgeDocumentLifecycle lifecycle,
            KnowledgeVectorIndex index,
            KnowledgeIndexCleanup cleanup,
            EmbeddingService embeddings,
            SearchAudit audit,
            Optional<KnowledgeLexicalSearch> lexical) {
        this.documents = documents;
        this.lifecycle = lifecycle;
        this.index = index;
        this.cleanup = cleanup;
        this.embeddings = embeddings;
        this.audit = audit;
        this.lexical = lexical;
    }

    @Override
    public List<KnowledgeDocumentView> docs(long owner) {
        return documents
                .selectList(
                        new QueryWrapper<KnowledgeDocument>()
                                .in("owner_id", 0, owner)
                                .eq("index_state", KnowledgeDocument.READY)
                                .orderByAsc("owner_id", "id"))
                .stream()
                .map(this::view)
                .toList();
    }

    private KnowledgeDocumentView view(KnowledgeDocument document) {
        return new KnowledgeDocumentView(
                document.id,
                document.title,
                document.source,
                document.body,
                document.ownerId == 0,
                TextChunker.split(document.body).size(),
                document.createdAt);
    }

    @Override
    public KnowledgeStatus status(long owner) {
        var list = docs(owner);
        return new KnowledgeStatus(
                embeddings.mode(),
                embeddings.collection(),
                index.ready(),
                list.size(),
                list.stream().mapToInt(KnowledgeDocumentView::chunks).sum());
    }

    @Override
    public KnowledgeDocumentView add(long owner, String title, String source, String body) {
        KnowledgeDocument draft = lifecycle.draft(owner, title, source, body);
        try {
            index.put(draft);
            if (!lifecycle.publish(draft.id)) {
                throw ApiException.conflict("知识文档状态已变化，请重新导入");
            }
            return view(draft);
        } catch (RuntimeException exception) {
            if (lifecycle.hide(draft.id, KnowledgeDocument.PENDING)) {
                cleanup.removeHidden(draft.id);
            }
            throw exception;
        }
    }

    @Override
    public void delete(long owner, long id) {
        var document = lifecycle.find(id);
        if (!published(document) || document.ownerId != owner) {
            throw ApiException.missing("个人文档不存在");
        }
        if (!lifecycle.hide(id, KnowledgeDocument.READY)) {
            throw ApiException.conflict("文档状态已变化");
        }
        cleanup.removeHidden(id);
    }

    @Override
    public KnowledgeSearch search(long owner, String query, int limit) {
        long started = System.nanoTime();
        try {
            int amount = Math.max(1, Math.min(limit, 8));
            int candidates = Math.min(30, Math.max(12, amount * 3));
            var textHits = lexical.flatMap(gateway -> gateway.find(owner, query, candidates));
            List<KnowledgeHit> vectorHits;
            boolean vectorAvailable = true;
            try {
                vectorHits = vectorHits(owner, query, candidates);
            } catch (ApiException exception) {
                if (textHits.isEmpty()) {
                    throw exception;
                }
                vectorAvailable = false;
                vectorHits = List.of();
            }
            var keywordHits = textHits.map(hits -> visible(owner, hits)).orElse(List.of());
            List<KnowledgeHit> hits;
            int unique;
            String method;
            if (vectorAvailable && textHits.isPresent()) {
                var ranked = HybridRanker.rank(vectorHits, keywordHits, amount);
                hits = ranked.hits();
                unique = ranked.uniqueCandidates();
                method = "RRF (k=60)";
            } else {
                var candidatesFromOneChannel = vectorAvailable ? vectorHits : keywordHits;
                hits = candidatesFromOneChannel.stream().limit(amount).toList();
                unique = candidatesFromOneChannel.size();
                method = vectorAvailable ? "COSINE" : "BM25";
            }
            String mode = vectorAvailable ? embeddings.mode() : "Elasticsearch 全文检索";
            if (vectorAvailable && textHits.isPresent()) {
                mode += " + Elasticsearch";
            }
            audit.record(
                    owner,
                    query,
                    mode,
                    hits.size(),
                    (System.nanoTime() - started) / 1_000_000,
                    true);
            return new KnowledgeSearch(
                    mode,
                    hits,
                    new RetrievalTrace(
                            vectorAvailable,
                            textHits.isPresent(),
                            vectorHits.size(),
                            keywordHits.size(),
                            unique,
                            method));
        } catch (RuntimeException exception) {
            audit.record(
                    owner,
                    query,
                    embeddings.mode(),
                    0,
                    (System.nanoTime() - started) / 1_000_000,
                    false);
            throw exception;
        }
    }

    @SuppressWarnings("unchecked")
    private List<KnowledgeHit> vectorHits(long owner, String query, int limit) {
        var raw = index.search(owner, query, limit);
        List<KnowledgeHit> candidates = new ArrayList<>();
        for (Map<String, Object> point : raw) {
            Map<String, Object> payload = (Map<String, Object>) point.get("payload");
            double score = ((Number) point.get("score")).doubleValue();
            if (score >= 0.04) {
                candidates.add(
                        new KnowledgeHit(
                                ((Number) payload.get("documentId")).longValue(),
                                "",
                                "",
                                ((Number) payload.get("chunk")).intValue(),
                                Math.round(score * 10000.0) / 10000.0,
                                (String) payload.get("text")));
            }
        }
        return visible(owner, candidates);
    }

    private List<KnowledgeHit> visible(long owner, List<KnowledgeHit> candidates) {
        var ids = candidates.stream().map(KnowledgeHit::documentId).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, KnowledgeDocument> matched = new HashMap<>();
        for (var document : documents.selectByIds(ids)) {
            matched.put(document.id, document);
        }
        List<KnowledgeHit> result = new ArrayList<>();
        for (KnowledgeHit hit : candidates) {
            var document = matched.get(hit.documentId());
            if (published(document) && (document.ownerId == 0 || document.ownerId == owner)) {
                result.add(
                        new KnowledgeHit(
                                hit.documentId(),
                                document.title,
                                document.source,
                                hit.chunk(),
                                hit.score(),
                                hit.text()));
            }
        }
        return result;
    }

    @Override
    public List<KnowledgeChunkView> chunks(long owner, long documentId) {
        KnowledgeDocument document = lifecycle.find(documentId);
        if (!published(document) || (document.ownerId != 0 && document.ownerId != owner)) {
            throw ApiException.missing("知识文档不存在");
        }
        var pieces = TextChunker.split(document.body);
        List<KnowledgeChunkView> result = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            result.add(new KnowledgeChunkView(i + 1, pieces.get(i).length(), pieces.get(i)));
        }
        return result;
    }

    @Override
    public KnowledgeDocumentView reindex(long owner, long documentId) {
        KnowledgeDocument document = lifecycle.find(documentId);
        if (!published(document) || document.ownerId != owner) {
            throw ApiException.missing("文档不存在或不可修改");
        }
        index.put(document);
        if (!published(lifecycle.find(documentId))) {
            // A concurrent deletion won the database state transition.
            cleanup.removeHidden(documentId);
            throw ApiException.missing("文档不存在或不可修改");
        }
        return view(document);
    }

    private boolean published(KnowledgeDocument document) {
        return document != null && KnowledgeDocument.READY.equals(document.indexState);
    }
}
