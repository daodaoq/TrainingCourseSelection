package cn.xuetu.knowledge.infrastructure;

import cn.xuetu.knowledge.entity.KnowledgeDocument;
import cn.xuetu.knowledge.mapper.KnowledgeMapper;
import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.service.EventOutbox;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Database-only transitions. The calling service chooses the short transaction boundary. */
@Component
public class KnowledgeDocumentLifecycle {
    private final KnowledgeMapper documents;
    private final EventOutbox outbox;

    public KnowledgeDocumentLifecycle(KnowledgeMapper documents, EventOutbox outbox) {
        this.documents = documents;
        this.outbox = outbox;
    }

    public KnowledgeDocument draft(long owner, String title, String source, String body) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.ownerId = owner;
        document.title = title.strip();
        document.source = source == null || source.isBlank() ? "个人导入" : source.strip();
        document.body = body.strip();
        document.createdAt = LocalDateTime.now();
        document.indexState = KnowledgeDocument.PENDING;
        documents.insert(document);
        return document;
    }

    public KnowledgeDocument find(long id) {
        return documents.selectById(id);
    }

    @Transactional
    public boolean publish(long id) {
        boolean changed = transition(id, KnowledgeDocument.PENDING, KnowledgeDocument.READY);
        if (changed) {
            outbox.publish(EventRoutes.KNOWLEDGE_INDEX, id);
        }
        return changed;
    }

    @Transactional
    public boolean hide(long id, String expectedState) {
        boolean changed = transition(id, expectedState, KnowledgeDocument.DELETING);
        if (changed && KnowledgeDocument.READY.equals(expectedState)) {
            outbox.publish(EventRoutes.KNOWLEDGE_INDEX, id);
        }
        return changed;
    }

    private boolean transition(long id, String from, String to) {
        return documents.update(
                        null,
                        new UpdateWrapper<KnowledgeDocument>()
                                .eq("id", id)
                                .eq("index_state", from)
                                .set("index_state", to))
                == 1;
    }

    public void finishDeletion(long id) {
        documents.delete(
                new QueryWrapper<KnowledgeDocument>()
                        .eq("id", id)
                        .eq("index_state", KnowledgeDocument.DELETING));
    }

    public List<Long> deletingIds() {
        return documents
                .selectList(
                        new QueryWrapper<KnowledgeDocument>()
                                .select("id")
                                .eq("index_state", KnowledgeDocument.DELETING)
                                .orderByAsc("id")
                                .last("LIMIT 20"))
                .stream()
                .map(d -> d.id)
                .toList();
    }

    public List<Long> expiredDrafts() {
        // A terminated synchronous request or an exhausted import may leave a hidden draft.
        return documents.expiredDrafts(LocalDateTime.now().minusHours(1));
    }
}
