package cn.xuetu.attachment.service.impl;

import cn.xuetu.attachment.domain.AttachmentFiles;
import cn.xuetu.attachment.dto.AssignmentAttachments;
import cn.xuetu.attachment.dto.AttachmentDownload;
import cn.xuetu.attachment.dto.AttachmentStatistics;
import cn.xuetu.attachment.dto.AttachmentView;
import cn.xuetu.attachment.entity.BusinessAttachment;
import cn.xuetu.attachment.mapper.BusinessAttachmentMapper;
import cn.xuetu.attachment.service.BusinessAttachmentService;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.instructor.service.InstructorService;
import cn.xuetu.learning.service.LearningService;
import cn.xuetu.storage.infrastructure.MinioObjectStore;
import cn.xuetu.support.dto.TicketView;
import cn.xuetu.support.mapper.TicketMapper;
import cn.xuetu.support.service.SupportService;
import cn.xuetu.teaching.dto.AssignmentView;
import cn.xuetu.teaching.entity.Submission;
import cn.xuetu.teaching.mapper.SubmissionMapper;
import cn.xuetu.teaching.service.TeachingService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class BusinessAttachmentServiceImpl implements BusinessAttachmentService {
    private static final Logger log = LoggerFactory.getLogger(BusinessAttachmentServiceImpl.class);
    private static final String MATERIAL = "ASSIGNMENT_MATERIAL";
    private static final String SUBMISSION = "SUBMISSION_FILE";
    private static final String MESSAGE = "TICKET_MESSAGE";
    private static final String ACTIVE = "ACTIVE";
    private static final String DELETING = "DELETING";

    private final BusinessAttachmentMapper attachments;
    private final SubmissionMapper submissions;
    private final TicketMapper tickets;
    private final TeachingService teaching;
    private final SupportService support;
    private final LearningService learning;
    private final InstructorService instructors;
    private final AuthService auth;
    private final MinioObjectStore storage;

    public BusinessAttachmentServiceImpl(
            BusinessAttachmentMapper attachments,
            SubmissionMapper submissions,
            TicketMapper tickets,
            TeachingService teaching,
            SupportService support,
            LearningService learning,
            InstructorService instructors,
            AuthService auth,
            MinioObjectStore storage) {
        this.attachments = attachments;
        this.submissions = submissions;
        this.tickets = tickets;
        this.teaching = teaching;
        this.support = support;
        this.learning = learning;
        this.instructors = instructors;
        this.auth = auth;
        this.storage = storage;
    }

    private void requireStudent(long account) {
        if (!"STUDENT".equals(auth.role(account))) {
            throw forbidden();
        }
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "无权访问该业务附件");
    }

    private void requireClass(long account, long classId, boolean write) {
        switch (auth.role(account)) {
            case "ADMIN" -> {}
            case "TEACHER" -> {
                if (write) {
                    instructors.requireClassForUpdate(account, classId);
                } else {
                    instructors.requireClass(account, classId);
                }
            }
            case "STUDENT" -> {
                if (write
                        || learning.list(account).stream()
                                .noneMatch(
                                        record ->
                                                record.classId() == classId
                                                        && !"CLOSED".equals(record.status()))) {
                    throw forbidden();
                }
            }
            default -> throw forbidden();
        }
    }

    private void requireSubmission(long account, long id) {
        Submission submission = submissions.selectById(id);
        if (submission == null) {
            throw ApiException.missing("作业提交不存在");
        }
        if ("STUDENT".equals(auth.role(account)) && submission.studentId != account) {
            throw forbidden();
        }
        requireClass(account, teaching.assignmentClass(submission.assignmentId), false);
    }

    private void requireTicket(long account, long id) {
        var ticket = tickets.selectById(id);
        if (ticket == null) {
            throw ApiException.missing("咨询工单不存在");
        }
        String role = auth.role(account);
        if (!"ADMIN".equals(role) && !("STUDENT".equals(role) && ticket.studentId == account)) {
            throw forbidden();
        }
    }

    private List<BusinessAttachment> active(String type, long target) {
        return attachments.selectList(
                new QueryWrapper<BusinessAttachment>()
                        .eq("business_type", type)
                        .eq("target_id", target)
                        .eq("state", ACTIVE)
                        .orderByAsc("id"));
    }

    private List<AttachmentView> views(List<BusinessAttachment> rows) {
        return rows.stream().map(AttachmentView::from).toList();
    }

    @Override
    public AssignmentAttachments assignment(long account, long id) {
        requireClass(account, teaching.assignmentClass(id), false);
        List<AttachmentView> own = List.of();
        if ("STUDENT".equals(auth.role(account))) {
            Submission submission =
                    submissions.selectOne(
                            new QueryWrapper<Submission>()
                                    .eq("assignment_id", id)
                                    .eq("student_id", account));
            if (submission != null) {
                own = views(active(SUBMISSION, submission.id));
            }
        }
        return new AssignmentAttachments(views(active(MATERIAL, id)), own);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<AttachmentView> addMaterials(long account, long id, List<MultipartFile> files) {
        if ("STUDENT".equals(auth.role(account))) {
            throw forbidden();
        }
        List<AttachmentFiles.Prepared> prepared = AttachmentFiles.prepare(files);
        if (prepared.isEmpty()) {
            throw ApiException.bad("请选择作业资料");
        }
        // Serialize edits to the material collection, including concurrent deletions.
        requireClass(account, teaching.assignmentClass(id), true);
        if (attachments.lockAssignment(id) == null) {
            throw ApiException.missing("作业不存在");
        }
        if (active(MATERIAL, id).size() + prepared.size() > AttachmentFiles.MAX_COUNT) {
            throw ApiException.bad("每项作业最多保留 3 个任务附件");
        }
        store(account, MATERIAL, id, id, prepared);
        return views(active(MATERIAL, id));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void removeMaterial(long account, long id, long attachmentId) {
        if ("STUDENT".equals(auth.role(account))) {
            throw forbidden();
        }
        requireClass(account, teaching.assignmentClass(id), true);
        if (attachments.lockAssignment(id) == null) {
            throw ApiException.missing("作业不存在");
        }
        BusinessAttachment file = attachments.selectById(attachmentId);
        if (file == null
                || !MATERIAL.equals(file.businessType)
                || file.targetId != id
                || !ACTIVE.equals(file.state)) {
            throw ApiException.missing("作业资料不存在");
        }
        retire(file);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AssignmentView submit(long account, long id, String content, List<MultipartFile> files) {
        requireStudent(account);
        List<AttachmentFiles.Prepared> prepared = AttachmentFiles.prepare(files);
        String body = body(content, prepared, 20000, false);
        // TeachingService locks the student and existing submission and rejects graded/late work.
        AssignmentView view = teaching.submit(account, id, body);
        if (!prepared.isEmpty()) {
            for (BusinessAttachment previous : active(SUBMISSION, view.submission().id)) {
                retire(previous);
            }
            store(account, SUBMISSION, view.submission().id, id, prepared);
        }
        return view;
    }

    @Override
    public List<AttachmentView> submission(long account, long id) {
        requireSubmission(account, id);
        return views(active(SUBMISSION, id));
    }

    @Override
    public List<AttachmentView> ticket(long account, long id) {
        requireTicket(account, id);
        return views(
                attachments.selectList(
                        new QueryWrapper<BusinessAttachment>()
                                .eq("business_type", MESSAGE)
                                .eq("parent_id", id)
                                .eq("state", ACTIVE)
                                .orderByAsc("id")));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TicketView createTicket(
            long account,
            String title,
            String category,
            String content,
            Long orderId,
            List<MultipartFile> files) {
        requireStudent(account);
        if (title == null || title.isBlank() || title.length() > 160) {
            throw ApiException.bad("工单标题不能为空且不得超过 160 字符");
        }
        List<AttachmentFiles.Prepared> prepared = AttachmentFiles.prepare(files);
        TicketView view =
                support.createTicket(
                        account, title, category, body(content, prepared, 5000, false), orderId);
        saveMessage(account, view, prepared);
        return view;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TicketView reply(
            long account,
            long id,
            String content,
            String status,
            String priority,
            List<MultipartFile> files) {
        List<AttachmentFiles.Prepared> prepared = AttachmentFiles.prepare(files);
        requireTicket(account, id);
        boolean admin = "ADMIN".equals(auth.role(account));
        if (admin && (status == null || priority == null)) {
            throw ApiException.bad("请选择工单状态与优先级");
        }
        // SupportService holds a ticket row lock until this enclosing transaction completes.
        String body = body(content, prepared, 5000, admin);
        TicketView view =
                admin
                        ? support.adminReply(account, id, body, status, priority)
                        : support.reply(account, id, body);
        saveMessage(account, view, prepared);
        return view;
    }

    private String body(
            String content, List<AttachmentFiles.Prepared> prepared, int max, boolean optional) {
        String body = content == null ? "" : content.strip();
        if (body.length() > max) {
            throw ApiException.bad("正文不得超过 " + max + " 字符");
        }
        if (body.isEmpty()) {
            if (!prepared.isEmpty()) {
                return "附件已上传";
            }
            if (!optional) {
                throw ApiException.bad("请填写正文或添加附件");
            }
        }
        return body;
    }

    private void saveMessage(
            long account, TicketView view, List<AttachmentFiles.Prepared> prepared) {
        if (!prepared.isEmpty()) {
            long messageId = view.messages().get(view.messages().size() - 1).id();
            store(account, MESSAGE, messageId, view.id(), prepared);
        }
    }

    private void store(
            long account,
            String type,
            long target,
            long parent,
            List<AttachmentFiles.Prepared> files) {
        for (AttachmentFiles.Prepared file : files) {
            BusinessAttachment row = new BusinessAttachment();
            row.businessType = type;
            row.targetId = target;
            row.parentId = parent;
            row.uploadedBy = account;
            row.originalName = file.name();
            row.sizeBytes = (long) file.bytes().length;
            row.sha256 = file.sha256();
            row.objectKey = "business-attachments/" + type + "/" + target + "/" + UUID.randomUUID();
            row.state = ACTIVE;
            row.createdAt = LocalDateTime.now();
            // Compensate object writes if any later database operation rolls back.
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            if (status == STATUS_ROLLED_BACK) {
                                try {
                                    storage.remove(row.objectKey);
                                } catch (RuntimeException error) {
                                    log.warn(
                                            "Rollback could not remove attachment object {}",
                                            row.objectKey);
                                }
                            }
                        }
                    });
            storage.put(row.objectKey, file.bytes(), "application/octet-stream");
            attachments.insert(row);
        }
    }

    private void retire(BusinessAttachment file) {
        file.state = DELETING;
        attachments.updateById(file);
    }

    @Scheduled(fixedDelay = 60000)
    public void cleanRetiredAttachments() {
        for (BusinessAttachment file :
                attachments.selectList(
                        new QueryWrapper<BusinessAttachment>()
                                .eq("state", DELETING)
                                .orderByAsc("id")
                                .last("LIMIT 50"))) {
            try {
                storage.remove(file.objectKey);
                attachments.deleteById(file.id);
            } catch (RuntimeException error) {
                log.warn("Attachment {} could not be removed; will retry", file.id);
            }
        }
    }

    @Override
    public AttachmentStatistics statistics(long account) {
        if (!"ADMIN".equals(auth.role(account))) {
            throw forbidden();
        }
        return new AttachmentStatistics(
                countActive(MATERIAL),
                countActive(SUBMISSION),
                countActive(MESSAGE),
                attachments.selectCount(
                        new QueryWrapper<BusinessAttachment>().eq("state", DELETING)));
    }

    private long countActive(String type) {
        return attachments.selectCount(
                new QueryWrapper<BusinessAttachment>()
                        .eq("business_type", type)
                        .eq("state", ACTIVE));
    }

    @Override
    public AttachmentDownload download(long account, long id) {
        BusinessAttachment file = attachments.selectById(id);
        if (file == null || !ACTIVE.equals(file.state)) {
            throw ApiException.missing("附件不存在");
        }
        switch (file.businessType) {
            case MATERIAL -> requireClass(account, teaching.assignmentClass(file.targetId), false);
            case SUBMISSION -> requireSubmission(account, file.targetId);
            case MESSAGE -> requireTicket(account, file.parentId);
            default -> throw forbidden();
        }
        byte[] bytes = storage.get(file.objectKey, file.sizeBytes);
        if (bytes.length != file.sizeBytes || !AttachmentFiles.sha256(bytes).equals(file.sha256)) {
            throw ApiException.conflict("附件完整性校验失败");
        }
        return new AttachmentDownload(file.originalName, bytes);
    }
}
