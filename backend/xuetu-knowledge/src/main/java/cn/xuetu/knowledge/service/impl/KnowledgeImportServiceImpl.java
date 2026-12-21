package cn.xuetu.knowledge.service.impl;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.dto.ImportJobView;
import cn.xuetu.knowledge.entity.KnowledgeImportJob;
import cn.xuetu.knowledge.infrastructure.DocumentParser;
import cn.xuetu.knowledge.mapper.KnowledgeImportJobMapper;
import cn.xuetu.knowledge.service.KnowledgeImportService;
import cn.xuetu.knowledge.service.KnowledgeService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class KnowledgeImportServiceImpl implements KnowledgeImportService {
    private final KnowledgeImportJobMapper jobs;
    private final DocumentParser parser;
    private final KnowledgeService knowledge;

    public KnowledgeImportServiceImpl(
            KnowledgeImportJobMapper jobs, DocumentParser parser, KnowledgeService knowledge) {
        this.jobs = jobs;
        this.parser = parser;
        this.knowledge = knowledge;
    }

    @Override
    public ImportJobView upload(long ownerId, MultipartFile file, String title) {
        var parsed = parser.parse(file);
        if (jobs.selectCount(
                        new QueryWrapper<KnowledgeImportJob>()
                                .eq("owner_id", ownerId)
                                .in("status", "PENDING", "RUNNING"))
                >= 5) {
            throw ApiException.conflict("最多同时处理 5 个索引任务，请等待已有任务完成");
        }
        KnowledgeImportJob job = new KnowledgeImportJob();
        job.ownerId = ownerId;
        String label = title == null || title.isBlank() ? parsed.fileName() : title.strip();
        job.title = label.substring(0, Math.min(label.length(), 160));
        job.source = parsed.fileName();
        job.fileName = parsed.fileName();
        job.fileType = parsed.type();
        job.extractedText = parsed.body();
        job.textLength = parsed.body().length();
        job.pageCount = parsed.pages();
        job.status = "PENDING";
        job.attempts = 0;
        job.createdAt = LocalDateTime.now();
        job.updatedAt = job.createdAt;
        jobs.insert(job);
        return view(job);
    }

    @Override
    public List<ImportJobView> jobs(long ownerId) {
        return jobs
                .selectList(
                        new QueryWrapper<KnowledgeImportJob>()
                                .eq("owner_id", ownerId)
                                .orderByDesc("created_at", "id")
                                .last("LIMIT 50"))
                .stream()
                .map(this::view)
                .toList();
    }

    @Override
    @Transactional
    public ImportJobView retry(long ownerId, long id) {
        var job = jobs.lock(id);
        if (job == null || job.ownerId != ownerId) throw ApiException.missing("导入任务不存在");
        if (!"FAILED".equals(job.status) || job.attempts >= 3)
            throw ApiException.conflict("当前任务不可重试");
        job.status = "PENDING";
        job.errorMessage = "";
        job.updatedAt = LocalDateTime.now();
        jobs.updateById(job);
        return view(job);
    }

    @Override
    public List<Long> pendingJobs() {
        return jobs
                .selectList(
                        new QueryWrapper<KnowledgeImportJob>()
                                .eq("status", "PENDING")
                                .orderByAsc("created_at")
                                .last("LIMIT 3"))
                .stream()
                .map(j -> j.id)
                .toList();
    }

    @Override
    public boolean claim(long id) {
        return jobs.update(
                        null,
                        new UpdateWrapper<KnowledgeImportJob>()
                                .eq("id", id)
                                .eq("status", "PENDING")
                                .lt("attempts", 3)
                                .set("status", "RUNNING")
                                .setSql("attempts = attempts + 1")
                                .set("updated_at", LocalDateTime.now()))
                == 1;
    }

    @Override
    @Transactional
    public void process(long id) {
        KnowledgeImportJob job = jobs.lock(id);
        if (job == null || !"RUNNING".equals(job.status)) return;
        var document = knowledge.add(job.ownerId, job.title, job.source, job.extractedText);
        job.documentId = document.id();
        job.status = "SUCCEEDED";
        job.errorMessage = "";
        job.updatedAt = LocalDateTime.now();
        job.extractedText = "";
        jobs.updateById(job);
    }

    @Override
    public void fail(long id, String reason) {
        jobs.update(
                null,
                new UpdateWrapper<KnowledgeImportJob>()
                        .eq("id", id)
                        .eq("status", "RUNNING")
                        .set("status", "FAILED")
                        .set("error_message", reason.substring(0, Math.min(500, reason.length())))
                        .set("updated_at", LocalDateTime.now()));
    }

    @Override
    public void recoverStaleJobs() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(15);
        jobs.update(
                null,
                new UpdateWrapper<KnowledgeImportJob>()
                        .eq("status", "RUNNING")
                        .lt("updated_at", cutoff)
                        .lt("attempts", 3)
                        .set("status", "PENDING")
                        .set("updated_at", LocalDateTime.now()));
        jobs.update(
                null,
                new UpdateWrapper<KnowledgeImportJob>()
                        .eq("status", "RUNNING")
                        .lt("updated_at", cutoff)
                        .ge("attempts", 3)
                        .set("status", "FAILED")
                        .set("error_message", "任务长时间未完成")
                        .set("updated_at", LocalDateTime.now()));
    }

    private ImportJobView view(KnowledgeImportJob job) {
        return new ImportJobView(
                job.id,
                job.title,
                job.source,
                job.fileName,
                job.fileType,
                job.textLength,
                job.pageCount,
                job.status,
                job.attempts,
                job.documentId,
                job.errorMessage,
                job.createdAt,
                job.updatedAt);
    }
}
