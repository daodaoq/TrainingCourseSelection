package cn.xuetu.knowledge.service.impl;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.dto.ImportJobView;
import cn.xuetu.knowledge.entity.KnowledgeDocument;
import cn.xuetu.knowledge.entity.KnowledgeImportJob;
import cn.xuetu.knowledge.infrastructure.DocumentParser;
import cn.xuetu.knowledge.infrastructure.KnowledgeDocumentLifecycle;
import cn.xuetu.knowledge.infrastructure.KnowledgeVectorIndex;
import cn.xuetu.knowledge.mapper.KnowledgeImportJobMapper;
import cn.xuetu.knowledge.service.KnowledgeImportService;
import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.service.EventOutbox;
import cn.xuetu.storage.service.ObjectStorageService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class KnowledgeImportServiceImpl implements KnowledgeImportService {
    private final Semaphore parsingSlots = new Semaphore(2);
    private final KnowledgeImportJobMapper jobs;
    private final DocumentParser parser;
    private final KnowledgeDocumentLifecycle documents;
    private final KnowledgeVectorIndex index;
    private final TransactionTemplate transactions;
    private final ObjectStorageService storage;
    private final EventOutbox outbox;

    public KnowledgeImportServiceImpl(
            KnowledgeImportJobMapper jobs,
            DocumentParser parser,
            KnowledgeDocumentLifecycle documents,
            KnowledgeVectorIndex index,
            PlatformTransactionManager transactionManager,
            ObjectStorageService storage,
            EventOutbox outbox) {
        this.jobs = jobs;
        this.parser = parser;
        this.documents = documents;
        this.index = index;
        this.transactions = new TransactionTemplate(transactionManager);
        this.storage = storage;
        this.outbox = outbox;
    }

    @Override
    public ImportJobView upload(long ownerId, MultipartFile file, String title) {
        checkQuota(ownerId);
        if (!parsingSlots.tryAcquire()) {
            throw new ApiException(
                    org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "文档解析繁忙，请稍后重试");
        }
        DocumentParser.ParsedDocument parsed;
        try {
            parsed = parser.parse(file);
        } finally {
            parsingSlots.release();
        }
        var original = storage.archive(ownerId, ObjectStorageService.KNOWLEDGE_IMPORT, file);
        try {
            return Objects.requireNonNull(
                    transactions.execute(
                            status -> createJob(ownerId, parsed, title, original.id())));
        } catch (RuntimeException exception) {
            storage.discardImport(ownerId, original.id());
            throw exception;
        }
    }

    private void checkQuota(long ownerId) {
        if (jobs.selectCount(
                        new QueryWrapper<KnowledgeImportJob>()
                                .eq("owner_id", ownerId)
                                .in("status", "PENDING", "RUNNING"))
                >= 5) {
            throw ApiException.conflict("最多同时处理 5 个索引任务，请等待已有任务完成");
        }
    }

    private void lockQuota(long ownerId) {
        jobs.ensureQuotaOwner(ownerId);
        jobs.lockQuotaOwner(ownerId);
    }

    private ImportJobView createJob(
            long ownerId, DocumentParser.ParsedDocument parsed, String title, long fileId) {
        lockQuota(ownerId);
        checkQuota(ownerId);
        KnowledgeImportJob job = new KnowledgeImportJob();
        job.ownerId = ownerId;
        job.fileId = fileId;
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
        outbox.publish(EventRoutes.KNOWLEDGE_IMPORT, job.id);
        return view(job);
    }

    @Override
    public List<ImportJobView> jobs(long ownerId) {
        return jobs
                .selectList(
                        new QueryWrapper<KnowledgeImportJob>()
                                .eq("owner_id", ownerId)
                                .select(
                                        "id",
                                        "title",
                                        "source",
                                        "file_name",
                                        "file_type",
                                        "text_length",
                                        "page_count",
                                        "status",
                                        "attempts",
                                        "document_id",
                                        "file_id",
                                        "error_message",
                                        "created_at",
                                        "updated_at")
                                .orderByDesc("created_at", "id")
                                .last("LIMIT 50"))
                .stream()
                .map(this::view)
                .toList();
    }

    @Override
    @Transactional
    public ImportJobView retry(long ownerId, long id) {
        lockQuota(ownerId);
        var job = jobs.lock(id);
        if (job == null || job.ownerId != ownerId) {
            throw ApiException.missing("导入任务不存在");
        }
        checkQuota(ownerId);
        if (!"FAILED".equals(job.status) || job.attempts >= 3) {
            throw ApiException.conflict("当前任务不可重试");
        }
        job.status = "PENDING";
        job.errorMessage = "";
        job.updatedAt = LocalDateTime.now();
        jobs.updateById(job);
        outbox.publish(EventRoutes.KNOWLEDGE_IMPORT, job.id);
        return view(job);
    }

    @Override
    public List<Long> pendingJobs() {
        return jobs
                .selectList(
                        new QueryWrapper<KnowledgeImportJob>()
                                .eq("status", "PENDING")
                                .select("id")
                                .orderByAsc("created_at")
                                .last("LIMIT 3"))
                .stream()
                .map(j -> j.id)
                .toList();
    }

    @Override
    @Transactional
    public Integer claim(long id) {
        int changed =
                jobs.update(
                        null,
                        new UpdateWrapper<KnowledgeImportJob>()
                                .eq("id", id)
                                .eq("status", "PENDING")
                                .lt("attempts", 3)
                                .set("status", "RUNNING")
                                .setSql("attempts = attempts + 1")
                                .set("updated_at", LocalDateTime.now()));
        return changed == 1 ? jobs.selectById(id).attempts : null;
    }

    @Override
    public void process(long id, int attempt) {
        // Persist a stable document ID in a short transaction before calling external services.
        KnowledgeDocument draft = transactions.execute(status -> prepareDraft(id, attempt));
        if (draft == null) {
            return;
        }

        index.put(draft);

        // Publish the document and the job result atomically; stale workers cannot complete a newer
        // attempt.
        transactions.executeWithoutResult(status -> complete(id, attempt, draft.id));
    }

    private KnowledgeDocument prepareDraft(long id, int attempt) {
        KnowledgeImportJob job = jobs.lock(id);
        if (!runningAttempt(job, attempt)) {
            return null;
        }
        KnowledgeDocument draft = job.documentId == null ? null : documents.find(job.documentId);
        if (draft == null) {
            draft = documents.draft(job.ownerId, job.title, job.source, job.extractedText);
            job.documentId = draft.id;
            job.updatedAt = LocalDateTime.now();
            jobs.updateById(job);
        }
        if (!KnowledgeDocument.PENDING.equals(draft.indexState)) {
            throw ApiException.conflict("知识文档状态已变化");
        }
        return draft;
    }

    private void complete(long id, int attempt, long documentId) {
        KnowledgeImportJob job = jobs.lock(id);
        if (!runningAttempt(job, attempt) || !Objects.equals(job.documentId, documentId)) {
            return;
        }
        if (!documents.publish(documentId)) {
            throw ApiException.conflict("知识文档状态已变化");
        }
        job.status = "SUCCEEDED";
        job.errorMessage = "";
        job.updatedAt = LocalDateTime.now();
        job.extractedText = "";
        jobs.updateById(job);
    }

    private boolean runningAttempt(KnowledgeImportJob job, int attempt) {
        return job != null && "RUNNING".equals(job.status) && job.attempts == attempt;
    }

    @Override
    public void fail(long id, int attempt, String reason) {
        jobs.update(
                null,
                new UpdateWrapper<KnowledgeImportJob>()
                        .eq("id", id)
                        .eq("status", "RUNNING")
                        .eq("attempts", attempt)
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
                "SUCCEEDED".equals(job.status) ? job.documentId : null,
                job.fileId,
                job.errorMessage,
                job.createdAt,
                job.updatedAt);
    }
}
