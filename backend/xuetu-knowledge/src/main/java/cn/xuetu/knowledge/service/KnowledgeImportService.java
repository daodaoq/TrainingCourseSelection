package cn.xuetu.knowledge.service;

import cn.xuetu.knowledge.dto.ImportJobView;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface KnowledgeImportService {
    ImportJobView upload(long ownerId, MultipartFile file, String title);

    List<ImportJobView> jobs(long ownerId);

    ImportJobView retry(long ownerId, long id);

    List<Long> pendingJobs();

    boolean claim(long id);

    void process(long id);

    void fail(long id, String reason);

    void recoverStaleJobs();
}
