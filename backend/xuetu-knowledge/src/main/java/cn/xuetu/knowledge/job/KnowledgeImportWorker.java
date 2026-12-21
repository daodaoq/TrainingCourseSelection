package cn.xuetu.knowledge.job;

import cn.xuetu.knowledge.infrastructure.KnowledgeVectorIndex;
import cn.xuetu.knowledge.service.KnowledgeImportService;
import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.dto.EventMessage;
import cn.xuetu.messaging.service.EventOutbox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class KnowledgeImportWorker {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeImportWorker.class);
    private final KnowledgeImportService imports;
    private final KnowledgeVectorIndex index;
    private final EventOutbox outbox;

    public KnowledgeImportWorker(
            KnowledgeImportService imports, KnowledgeVectorIndex index, EventOutbox outbox) {
        this.imports = imports;
        this.index = index;
        this.outbox = outbox;
    }

    @Scheduled(fixedDelayString = "${app.knowledge-import-scan-ms:5000}")
    public void reconcile() {
        imports.recoverStaleJobs();
        for (long id : imports.pendingJobs()) {
            outbox.ensurePending(EventRoutes.KNOWLEDGE_IMPORT, id);
        }
    }

    @RabbitListener(queues = EventRoutes.KNOWLEDGE_QUEUE)
    public void receive(String payload) {
        var event = EventMessage.decode(payload);
        if (!outbox.accepts(EventRoutes.KNOWLEDGE_IMPORT, event)) {
            return;
        }
        if (!index.ready()) {
            outbox.defer(event.eventId(), "向量库尚未就绪");
            return;
        }
        try {
            Integer attempt = imports.claim(event.aggregateId());
            if (attempt == null) {
                outbox.consumed(event.eventId());
                return;
            }
            try {
                imports.process(event.aggregateId(), attempt);
            } catch (RuntimeException exception) {
                log.warn(
                        "Knowledge import {} failed: {}",
                        event.aggregateId(),
                        exception.getClass().getSimpleName());
                imports.fail(
                        event.aggregateId(),
                        attempt,
                        exception.getMessage() == null ? "索引任务失败" : exception.getMessage());
            }
            outbox.consumed(event.eventId());
        } catch (RuntimeException exception) {
            outbox.defer(event.eventId(), exception.getClass().getSimpleName());
        }
    }
}
