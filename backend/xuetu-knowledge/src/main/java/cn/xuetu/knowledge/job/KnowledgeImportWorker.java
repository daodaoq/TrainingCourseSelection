package cn.xuetu.knowledge.job;

import cn.xuetu.knowledge.infrastructure.KnowledgeVectorIndex;
import cn.xuetu.knowledge.service.KnowledgeImportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class KnowledgeImportWorker {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeImportWorker.class);
    private final KnowledgeImportService imports;
    private final KnowledgeVectorIndex index;

    public KnowledgeImportWorker(KnowledgeImportService imports, KnowledgeVectorIndex index) {
        this.imports = imports;
        this.index = index;
    }

    @Scheduled(fixedDelayString = "${app.knowledge-import-scan-ms:3000}")
    public void process() {
        imports.recoverStaleJobs();
        if (!index.ready()) {
            return;
        }
        for (long id : imports.pendingJobs()) {
            if (!index.ready()) {
                return;
            }
            Integer attempt = imports.claim(id);
            if (attempt == null) {
                continue;
            }
            try {
                imports.process(id, attempt);
            } catch (Exception exception) {
                log.warn("Knowledge import job {} failed", id, exception);
                imports.fail(
                        id,
                        attempt,
                        exception.getMessage() == null ? "索引任务失败" : exception.getMessage());
            }
        }
    }
}
