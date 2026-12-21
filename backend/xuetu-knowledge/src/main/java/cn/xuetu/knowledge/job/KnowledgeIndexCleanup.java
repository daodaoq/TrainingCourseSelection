package cn.xuetu.knowledge.job;

import cn.xuetu.knowledge.entity.KnowledgeDocument;
import cn.xuetu.knowledge.infrastructure.KnowledgeDocumentLifecycle;
import cn.xuetu.knowledge.infrastructure.KnowledgeVectorIndex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Hidden documents remain tombstones until their external vector points are removed. */
@Component
public class KnowledgeIndexCleanup {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeIndexCleanup.class);
    private final KnowledgeDocumentLifecycle documents;
    private final KnowledgeVectorIndex index;

    public KnowledgeIndexCleanup(KnowledgeDocumentLifecycle documents, KnowledgeVectorIndex index) {
        this.documents = documents;
        this.index = index;
    }

    @Scheduled(initialDelay = 30000, fixedDelay = 30000)
    public void cleanup() {
        for (long id : documents.expiredDrafts()) {
            documents.hide(id, KnowledgeDocument.PENDING);
        }
        for (long id : documents.deletingIds()) {
            if (!removeHidden(id)) {
                break;
            }
        }
    }

    public boolean removeHidden(long id) {
        try {
            index.remove(id);
            documents.finishDeletion(id);
            return true;
        } catch (RuntimeException exception) {
            log.warn(
                    "Knowledge document {} cleanup deferred: {}",
                    id,
                    exception.getClass().getSimpleName());
            return false;
        }
    }
}
