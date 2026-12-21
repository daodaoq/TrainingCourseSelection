package cn.xuetu.knowledge.service.impl;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.dto.KnowledgeChunkView;
import cn.xuetu.knowledge.dto.KnowledgeDocumentView;
import cn.xuetu.knowledge.dto.KnowledgeHit;
import cn.xuetu.knowledge.dto.KnowledgeSearch;
import cn.xuetu.knowledge.dto.KnowledgeStatus;
import cn.xuetu.knowledge.entity.KnowledgeDocument;
import cn.xuetu.knowledge.infrastructure.KnowledgeDocumentLifecycle;
import cn.xuetu.knowledge.infrastructure.KnowledgeVectorIndex;
import cn.xuetu.knowledge.infrastructure.TextChunker;
import cn.xuetu.knowledge.job.KnowledgeIndexCleanup;
import cn.xuetu.knowledge.mapper.KnowledgeMapper;
import cn.xuetu.knowledge.service.EmbeddingService;
import cn.xuetu.knowledge.service.KnowledgeService;
import cn.xuetu.knowledge.service.SearchAudit;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class KnowledgeServiceImpl implements KnowledgeService {
    private final KnowledgeMapper documents;
    private final KnowledgeDocumentLifecycle lifecycle;
    private final KnowledgeVectorIndex index;
    private final KnowledgeIndexCleanup cleanup;
    private final EmbeddingService embeddings;
    private final SearchAudit audit;

    public KnowledgeServiceImpl(
            KnowledgeMapper documents,
            KnowledgeDocumentLifecycle lifecycle,
            KnowledgeVectorIndex index,
            KnowledgeIndexCleanup cleanup,
            EmbeddingService embeddings,
            SearchAudit audit) {
        this.documents = documents;
        this.lifecycle = lifecycle;
        this.index = index;
        this.cleanup = cleanup;
        this.embeddings = embeddings;
        this.audit = audit;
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

    @SuppressWarnings("unchecked")
    @Override
    public KnowledgeSearch search(long owner, String query, int limit) {
        long started = System.nanoTime();
        try {
            limit = Math.max(1, Math.min(limit, 8));
            var raw = index.search(owner, query, limit + 3);
            List<KnowledgeHit> hits = new ArrayList<>();
            var ids =
                    raw.stream()
                            .map(point -> (Map<String, Object>) point.get("payload"))
                            .map(payload -> ((Number) payload.get("documentId")).longValue())
                            .distinct()
                            .toList();
            Map<Long, KnowledgeDocument> matched = new HashMap<>();
            if (!ids.isEmpty()) {
                for (var document : documents.selectByIds(ids)) {
                    matched.put(document.id, document);
                }
            }
            for (Map<String, Object> point : raw) {
                Map<String, Object> payload = (Map<String, Object>) point.get("payload");
                long id = ((Number) payload.get("documentId")).longValue();
                var document = matched.get(id);
                double score = ((Number) point.get("score")).doubleValue();
                if (!published(document)
                        || (document.ownerId != 0 && document.ownerId != owner)
                        || score < 0.04) {
                    continue;
                }
                hits.add(
                        new KnowledgeHit(
                                id,
                                document.title,
                                document.source,
                                ((Number) payload.get("chunk")).intValue(),
                                Math.round(score * 10000.0) / 10000.0,
                                (String) payload.get("text")));
                if (hits.size() >= limit) {
                    break;
                }
            }
            audit.record(
                    owner,
                    query,
                    embeddings.mode(),
                    hits.size(),
                    (System.nanoTime() - started) / 1_000_000,
                    true);
            return new KnowledgeSearch(embeddings.mode(), hits);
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
