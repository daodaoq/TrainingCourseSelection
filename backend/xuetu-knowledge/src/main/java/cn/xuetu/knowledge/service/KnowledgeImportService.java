package cn.xuetu.knowledge.service;

import cn.xuetu.knowledge.dto.ImportJobView;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface KnowledgeImportService {
    ImportJobView upload(long ownerId, MultipartFile file, String title);

    List<ImportJobView> jobs(long ownerId);

    ImportJobView retry(long ownerId, long id);

    List<Long> pendingJobs();

    Integer claim(long id);

    void process(long id, int attempt);

    void fail(long id, int attempt, String reason);

    void recoverStaleJobs();
}
