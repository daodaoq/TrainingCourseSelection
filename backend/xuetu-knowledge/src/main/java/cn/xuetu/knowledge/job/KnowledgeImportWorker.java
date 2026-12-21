package cn.xuetu.knowledge.job;

import cn.xuetu.knowledge.service.KnowledgeImportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class KnowledgeImportWorker {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeImportWorker.class);
    private final KnowledgeImportService imports;

    public KnowledgeImportWorker(KnowledgeImportService imports) {
        this.imports = imports;
    }

    @Scheduled(fixedDelayString = "${app.knowledge-import-scan-ms:3000}")
    public void process() {
        imports.recoverStaleJobs();
        for (long id : imports.pendingJobs()) {
            if (!imports.claim(id)) continue;
            try {
                imports.process(id);
            } catch (Exception exception) {
                log.warn("Knowledge import job {} failed", id, exception);
                imports.fail(
                        id, exception.getMessage() == null ? "索引任务失败" : exception.getMessage());
            }
        }
    }
}
