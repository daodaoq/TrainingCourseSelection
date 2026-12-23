package cn.xuetu.warning.service.impl;

import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.instructor.service.InstructorService;
import cn.xuetu.warning.dto.WarningCandidate;
import cn.xuetu.warning.entity.LearningWarning;
import cn.xuetu.warning.mapper.LearningWarningMapper;
import cn.xuetu.warning.mapper.WarningCandidateRepository;
import cn.xuetu.warning.service.LearningWarningService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LearningWarningServiceImpl implements LearningWarningService {
    private final AuthService auth;
    private final InstructorService instructors;
    private final LearningWarningMapper warnings;
    private final WarningCandidateRepository candidates;
    private final NotificationPublisher notifications;

    public LearningWarningServiceImpl(
            AuthService auth,
            InstructorService instructors,
            LearningWarningMapper warnings,
            WarningCandidateRepository candidates,
            NotificationPublisher notifications) {
        this.auth = auth;
        this.instructors = instructors;
        this.warnings = warnings;
        this.candidates = candidates;
        this.notifications = notifications;
    }

    @Override
    public PageResult<LearningWarning> list(long account, String status, PageQuery page) {
        QueryWrapper<LearningWarning> query = new QueryWrapper<>();
        switch (auth.role(account)) {
            case "STUDENT" -> query.eq("student_id", account);
            case "TEACHER" -> {
                var classes = instructors.myClasses(account).stream().map(c -> c.id()).toList();
                if (classes.isEmpty()) {
                    return PageResult.of(List.of(), 0, page);
                }
                query.in("class_id", classes);
            }
            case "ADMIN" -> {}
            default -> throw forbidden();
        }
        if (status != null && !status.isBlank()) {
            if (!List.of("OPEN", "FOLLOWED_UP", "RESOLVED").contains(status)) {
                throw ApiException.bad("预警状态无效");
            }
            query.eq("status", status);
        }
        long total = warnings.selectCount(query);
        var items =
                warnings.selectList(
                        query.last(
                                "ORDER BY CASE status WHEN 'OPEN' THEN 0 WHEN 'FOLLOWED_UP' THEN 1 ELSE 2 END, "
                                        + "CASE severity WHEN 'HIGH' THEN 0 ELSE 1 END, last_seen_at DESC, id DESC LIMIT "
                                        + page.size()
                                        + " OFFSET "
                                        + page.offset()));
        return PageResult.of(items, total, page);
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "没有该学习预警的处理权限");
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LearningWarning followUp(long account, long id, String note) {
        String role = auth.role(account);
        if (!List.of("TEACHER", "ADMIN").contains(role)) {
            throw forbidden();
        }
        if (note == null || note.isBlank() || note.length() > 500) {
            throw ApiException.bad("请填写不超过 500 字的跟进记录");
        }
        LearningWarning existing = warnings.selectById(id);
        if (existing == null) {
            throw ApiException.missing("预警不存在");
        }
        if ("TEACHER".equals(role)) {
            instructors.requireClassForUpdate(account, existing.classId);
        }
        LearningWarning row = warnings.lock(id);
        if ("RESOLVED".equals(row.status)) {
            throw ApiException.conflict("预警已解除");
        }
        row.status = "FOLLOWED_UP";
        row.handledBy = account;
        row.handledAt = LocalDateTime.now();
        row.followUp = note.strip();
        warnings.updateById(row);
        notifications.publish(
                row.studentId,
                "LEARNING_WARNING",
                "学习预警已跟进",
                row.courseTitle + " · " + row.followUp,
                "/warnings");
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Map<String, Integer> scanAsAdmin(long account) {
        if (!"ADMIN".equals(auth.role(account))) {
            throw forbidden();
        }
        return scan();
    }

    @Scheduled(initialDelay = 15000, fixedDelay = 600000)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void scheduledScan() {
        scan();
    }

    private Map<String, Integer> scan() {
        warnings.lockScan();
        List<WarningCandidate> detected = candidates.detect();
        Map<String, LearningWarning> existing = new HashMap<>();
        for (LearningWarning row : warnings.selectList(null)) {
            existing.put(key(row), row);
        }
        Set<String> active = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        int opened = 0;
        int resolved = 0;
        for (WarningCandidate candidate : detected) {
            active.add(candidate.key());
            var previous = existing.get(candidate.key());
            if (previous == null) {
                LearningWarning row = create(candidate, now);
                warnings.insert(row);
                notifyNew(row);
                opened++;
            } else {
                LearningWarning row = warnings.lock(previous.id);
                if ("RESOLVED".equals(row.status)) {
                    warnings.update(
                            null,
                            new UpdateWrapper<LearningWarning>()
                                    .eq("id", row.id)
                                    .set("status", "OPEN")
                                    .set("detail", candidate.detail())
                                    .set("severity", candidate.severity())
                                    .set("last_seen_at", now)
                                    .set("resolved_at", null)
                                    .set("handled_by", null)
                                    .set("handled_at", null)
                                    .set("follow_up", null));
                    row.detail = candidate.detail();
                    notifyNew(row);
                    opened++;
                } else {
                    warnings.update(
                            null,
                            new UpdateWrapper<LearningWarning>()
                                    .eq("id", row.id)
                                    .set("detail", candidate.detail())
                                    .set("severity", candidate.severity())
                                    .set("last_seen_at", now));
                }
            }
        }
        for (LearningWarning row : existing.values()) {
            if (!active.contains(key(row)) && !"RESOLVED".equals(row.status)) {
                warnings.update(
                        null,
                        new UpdateWrapper<LearningWarning>()
                                .eq("id", row.id)
                                .ne("status", "RESOLVED")
                                .set("status", "RESOLVED")
                                .set("resolved_at", now));
                resolved++;
            }
        }
        return Map.of("detected", detected.size(), "opened", opened, "resolved", resolved);
    }

    private String key(LearningWarning row) {
        return row.recordId + ":" + row.classId + ":" + row.warningType + ":" + row.targetId;
    }

    private LearningWarning create(WarningCandidate candidate, LocalDateTime now) {
        LearningWarning row = new LearningWarning();
        row.studentId = candidate.studentId();
        row.studentName = candidate.studentName();
        row.recordId = candidate.recordId();
        row.classId = candidate.classId();
        row.courseTitle = candidate.courseTitle();
        row.className = candidate.className();
        row.warningType = candidate.warningType();
        row.targetId = candidate.targetId();
        row.severity = candidate.severity();
        row.detail = candidate.detail();
        row.status = "OPEN";
        row.firstSeenAt = now;
        row.lastSeenAt = now;
        return row;
    }

    private void notifyNew(LearningWarning row) {
        notifications.publish(
                row.studentId,
                "LEARNING_WARNING",
                "学习预警提醒",
                row.courseTitle + " · " + row.detail,
                "/warnings");
    }
}
