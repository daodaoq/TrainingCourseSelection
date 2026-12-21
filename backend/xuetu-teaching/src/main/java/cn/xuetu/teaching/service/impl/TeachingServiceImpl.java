package cn.xuetu.teaching.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.AssessmentGate;
import cn.xuetu.common.contract.InstructorSchedulePolicy;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.learning.dto.LearningView;
import cn.xuetu.learning.service.LearningService;
import cn.xuetu.teaching.dto.AssignmentInput;
import cn.xuetu.teaching.dto.AssignmentView;
import cn.xuetu.teaching.dto.CertificateEligibility;
import cn.xuetu.teaching.dto.LessonInput;
import cn.xuetu.teaching.dto.LessonView;
import cn.xuetu.teaching.dto.SubmissionView;
import cn.xuetu.teaching.dto.TeachingAdminPlan;
import cn.xuetu.teaching.dto.TeachingTrack;
import cn.xuetu.teaching.entity.Assignment;
import cn.xuetu.teaching.entity.Certificate;
import cn.xuetu.teaching.entity.Lesson;
import cn.xuetu.teaching.entity.LessonCompletion;
import cn.xuetu.teaching.entity.Submission;
import cn.xuetu.teaching.mapper.AssignmentMapper;
import cn.xuetu.teaching.mapper.CertificateMapper;
import cn.xuetu.teaching.mapper.LessonCompletionMapper;
import cn.xuetu.teaching.mapper.LessonMapper;
import cn.xuetu.teaching.mapper.SubmissionMapper;
import cn.xuetu.teaching.service.TeachingService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeachingServiceImpl implements TeachingService {
    private final LessonMapper lessons;
    private final LessonCompletionMapper completions;
    private final AssignmentMapper assignments;
    private final SubmissionMapper submissions;
    private final CertificateMapper certificates;
    private final LearningService learning;
    private final CatalogService catalog;
    private final StudentMapper students;
    private final NotificationPublisher notices;
    private final AssessmentGate assessment;
    private final InstructorSchedulePolicy instructorSchedule;

    public TeachingServiceImpl(
            LessonMapper lessons,
            LessonCompletionMapper completions,
            AssignmentMapper assignments,
            SubmissionMapper submissions,
            CertificateMapper certificates,
            LearningService learning,
            CatalogService catalog,
            StudentMapper students,
            NotificationPublisher notices,
            AssessmentGate assessment,
            InstructorSchedulePolicy instructorSchedule) {
        this.lessons = lessons;
        this.completions = completions;
        this.assignments = assignments;
        this.submissions = submissions;
        this.certificates = certificates;
        this.learning = learning;
        this.catalog = catalog;
        this.students = students;
        this.notices = notices;
        this.assessment = assessment;
        this.instructorSchedule = instructorSchedule;
    }

    private List<Lesson> lessons(long classId) {
        return lessons.selectList(
                new QueryWrapper<Lesson>()
                        .eq("class_id", classId)
                        .orderByAsc("sort_order", "start_at", "id"));
    }

    private List<Assignment> assignments(long classId) {
        return assignments.selectList(
                new QueryWrapper<Assignment>()
                        .eq("class_id", classId)
                        .orderByAsc("deadline", "id"));
    }

    private LessonCompletion completion(long student, long lessonId) {
        return completions.selectOne(
                new QueryWrapper<LessonCompletion>()
                        .eq("student_id", student)
                        .eq("lesson_id", lessonId));
    }

    private Submission submission(long student, long assignmentId) {
        return submissions.selectOne(
                new QueryWrapper<Submission>()
                        .eq("student_id", student)
                        .eq("assignment_id", assignmentId));
    }

    private LearningView record(long student, long classId) {
        return learning.list(student).stream()
                .filter(l -> l.classId() == classId && !l.status().equals("CLOSED"))
                .findFirst()
                .orElseThrow(() -> ApiException.conflict("请先完成该班级报名缴费"));
    }

    private LearningView recordById(long student, long id) {
        return learning.list(student).stream()
                .filter(l -> l.id() == id && !l.status().equals("CLOSED"))
                .findFirst()
                .orElseThrow(() -> ApiException.missing("学习档案不存在"));
    }

    @Override
    public List<TeachingTrack> tracks(long student) {
        return learning.list(student).stream()
                .filter(l -> !l.status().equals("CLOSED"))
                .map(l -> track(student, l))
                .toList();
    }

    private TeachingTrack track(long student, LearningView l) {
        LocalDateTime now = LocalDateTime.now();
        var ls =
                lessons(l.classId()).stream()
                        .map(
                                x -> {
                                    var done = completion(student, x.id);
                                    return new LessonView(
                                            x,
                                            done != null,
                                            done == null && !x.startAt.isAfter(now),
                                            done == null ? null : done.completedAt);
                                })
                        .toList();
        var as =
                assignments(l.classId()).stream()
                        .map(
                                x -> {
                                    var sub = submission(student, x.id);
                                    return new AssignmentView(
                                            x,
                                            sub,
                                            !l.startDate().isAfter(LocalDate.now())
                                                    && x.deadline.isAfter(now)
                                                    && (sub == null
                                                            || !sub.status.equals("GRADED")));
                                })
                        .toList();
        return new TeachingTrack(l, ls, as, eligibility(student, l, ls, as));
    }

    private CertificateEligibility eligibility(
            long student, LearningView l, List<LessonView> ls, List<AssignmentView> as) {
        var existing =
                certificates.selectOne(new QueryWrapper<Certificate>().eq("record_id", l.id()));
        if (existing != null) {
            return new CertificateEligibility(true, "已获得证书", existing);
        }
        if (ls.isEmpty()) {
            return new CertificateEligibility(false, "教师尚未发布课时计划", null);
        }
        if (l.progress() < 100 || ls.stream().anyMatch(x -> !x.completed())) {
            return new CertificateEligibility(false, "请完成全部课时", null);
        }
        if (as.stream()
                .anyMatch(
                        a ->
                                a.submission() == null
                                        || !"GRADED".equals(a.submission().status)
                                        || a.submission().score * 100
                                                < a.assignment().maxScore * 60)) {
            return new CertificateEligibility(false, "请完成全部作业并达到及格分数", null);
        }
        String restriction = assessment.certificateRestriction(student, l.classId());
        if (restriction != null) {
            return new CertificateEligibility(false, restriction, null);
        }
        return new CertificateEligibility(true, "已满足结业条件", null);
    }

    @Transactional
    @Override
    public TeachingTrack checkIn(long student, long lessonId) {
        students.lock(student);
        var lesson = lessons.selectById(lessonId);
        if (lesson == null) {
            throw ApiException.missing("课时不存在");
        }
        var l = record(student, lesson.classId);
        if (lesson.startAt.isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("本课时尚未开始");
        }
        if (completion(student, lesson.id) == null) {
            LessonCompletion c = new LessonCompletion();
            c.studentId = student;
            c.lessonId = lesson.id;
            c.completedAt = LocalDateTime.now();
            completions.insert(c);
        }
        var all = lessons(lesson.classId);
        long done = all.stream().filter(x -> completion(student, x.id) != null).count();
        int progress = (int) (done * 100 / all.size());
        if (progress > l.progress()) {
            l = learning.updateProgress(student, l.id(), progress);
        }
        return track(student, l);
    }

    @Transactional
    @Override
    public AssignmentView submit(long student, long assignmentId, String content) {
        students.lock(student);
        var a = assignments.selectById(assignmentId);
        if (a == null) {
            throw ApiException.missing("作业不存在");
        }
        var l = record(student, a.classId);
        if (l.startDate().isAfter(LocalDate.now()) || !a.deadline.isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("作业当前不可提交");
        }
        if (content == null || content.isBlank() || content.length() > 20000) {
            throw ApiException.bad("作业内容不能为空且不得超过 20000 字符");
        }
        Submission s = submission(student, assignmentId);
        if (s != null) {
            s = submissions.lock(s.id);
            if (s.status.equals("GRADED")) {
                throw ApiException.conflict("作业已批改，无法重复修改");
            }
        }
        if (s == null) {
            s = new Submission();
            s.assignmentId = a.id;
            s.studentId = student;
            s.content = content.strip();
            s.status = "SUBMITTED";
            s.submittedAt = LocalDateTime.now();
            submissions.insert(s);
        } else {
            s.content = content.strip();
            s.submittedAt = LocalDateTime.now();
            submissions.updateById(s);
        }
        return new AssignmentView(a, s, true);
    }

    @Override
    public List<Certificate> certificates(long student) {
        return certificates.selectList(
                new QueryWrapper<Certificate>().eq("student_id", student).orderByDesc("issued_at"));
    }

    @Override
    public CertificateEligibility certificateEligibility(long student, long recordId) {
        return track(student, recordById(student, recordId)).certificate();
    }

    @Transactional
    @Override
    public Certificate issue(long student, long recordId) {
        students.lock(student);
        var l = recordById(student, recordId);
        var eligibility = track(student, l).certificate();
        if (!eligibility.eligible()) {
            throw ApiException.conflict(eligibility.reason());
        }
        if (eligibility.certificate() != null) {
            return eligibility.certificate();
        }
        var c = catalog.course(l.courseId());
        Certificate cert = new Certificate();
        cert.recordId = l.id();
        cert.studentId = student;
        cert.courseId = c.id;
        cert.studentName = students.selectById(student).displayName;
        cert.courseTitle = c.title;
        cert.hours = c.hours;
        cert.code =
                "XT-CERT-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase(Locale.ROOT);
        cert.issuedAt = LocalDateTime.now();
        certificates.insert(cert);
        notices.publish(student, "TEACHING", "学习证书已发放", c.title + " · " + cert.code, "/teaching");
        return cert;
    }

    @Override
    public TeachingAdminPlan adminPlan(long classId) {
        var c = catalog.classView(classId);
        var ls = lessons(classId);
        var as = assignments(classId);
        List<SubmissionView> views = new ArrayList<>();
        for (var a : as) {
            for (var s :
                    submissions.selectList(
                            new QueryWrapper<Submission>()
                                    .eq("assignment_id", a.id)
                                    .orderByDesc("submitted_at"))) {
                views.add(new SubmissionView(s, students.selectById(s.studentId).displayName));
            }
        }
        int count =
                ls.stream()
                        .mapToInt(
                                l ->
                                        completions
                                                .selectCount(
                                                        new QueryWrapper<LessonCompletion>()
                                                                .eq("lesson_id", l.id))
                                                .intValue())
                        .sum();
        return new TeachingAdminPlan(classId, c.name(), ls, as, views, count);
    }

    @Override
    public long lessonClass(long lessonId) {
        Lesson lesson = lessons.selectById(lessonId);
        if (lesson == null) {
            throw ApiException.missing("课时不存在");
        }
        return lesson.classId;
    }

    @Override
    public long assignmentClass(long assignmentId) {
        Assignment assignment = assignments.selectById(assignmentId);
        if (assignment == null) {
            throw ApiException.missing("作业不存在");
        }
        return assignment.classId;
    }

    @Override
    public long submissionClass(long submissionId) {
        Submission submission = submissions.selectById(submissionId);
        if (submission == null) {
            throw ApiException.missing("作业提交不存在");
        }
        return assignmentClass(submission.assignmentId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    @Override
    public Lesson saveLesson(Long id, LessonInput r) {
        var c = catalog.classView(r.classId());
        if (!r.endAt().isAfter(r.startAt())
                || r.startAt().toLocalDate().isBefore(c.startDate())
                || r.endAt().toLocalDate().isAfter(c.endDate())) {
            throw ApiException.bad("课时须在班级教学日期内，且结束晚于开始");
        }
        Lesson l = id == null ? new Lesson() : lessons.selectById(id);
        if (l == null) {
            throw ApiException.missing("课时不存在");
        }
        if (id != null && !l.classId.equals(r.classId())) {
            throw ApiException.conflict("课时不可更换所属班级");
        }
        instructorSchedule.checkLesson(r.classId(), id, r.startAt(), r.endAt());
        l.classId = r.classId();
        l.title = r.title();
        l.objective = r.objective();
        l.content = r.content();
        l.startAt = r.startAt();
        l.endAt = r.endAt();
        l.sortOrder = r.sortOrder();
        if (id == null) {
            lessons.insert(l);
        } else {
            lessons.updateById(l);
        }
        return l;
    }

    @Transactional
    @Override
    public Assignment saveAssignment(Long id, AssignmentInput r) {
        var c = catalog.classView(r.classId());
        if (r.deadline().toLocalDate().isBefore(c.startDate())
                || r.deadline().toLocalDate().isAfter(c.endDate())) {
            throw ApiException.bad("截止日期须在班级教学日期内");
        }
        Assignment a = id == null ? new Assignment() : assignments.selectById(id);
        if (a == null) {
            throw ApiException.missing("作业不存在");
        }
        if (id != null && !a.classId.equals(r.classId())) {
            throw ApiException.conflict("作业不可更换所属班级");
        }
        if (id != null
                && !a.maxScore.equals(r.maxScore())
                && submissions.selectCount(new QueryWrapper<Submission>().eq("assignment_id", id))
                        > 0) {
            throw ApiException.conflict("已有提交记录，不能修改满分");
        }
        a.classId = r.classId();
        a.title = r.title();
        a.instructions = r.instructions();
        a.deadline = r.deadline();
        a.maxScore = r.maxScore();
        if (id == null) {
            a.createdAt = LocalDateTime.now();
            assignments.insert(a);
        } else {
            assignments.updateById(a);
        }
        return a;
    }

    @Transactional
    @Override
    public Submission grade(long admin, long id, int score, String feedback) {
        var s = submissions.lock(id);
        if (s == null) {
            throw ApiException.missing("作业提交不存在");
        }
        var a = assignments.selectById(s.assignmentId);
        if (score < 0 || score > a.maxScore) {
            throw ApiException.bad("评分须在 0 到满分之间");
        }
        s.score = score;
        s.feedback = feedback;
        s.status = "GRADED";
        s.gradedAt = LocalDateTime.now();
        s.graderId = admin;
        submissions.updateById(s);
        notices.publish(
                s.studentId,
                "TEACHING",
                "作业批改完成",
                a.title + " · " + score + "/" + a.maxScore + " 分",
                "/teaching");
        return s;
    }

    @Override
    public List<Certificate> allCertificates() {
        return certificates.selectList(new QueryWrapper<Certificate>().orderByDesc("issued_at"));
    }
}
