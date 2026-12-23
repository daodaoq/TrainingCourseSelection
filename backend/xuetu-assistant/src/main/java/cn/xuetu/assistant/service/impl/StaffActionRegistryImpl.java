package cn.xuetu.assistant.service.impl;

import cn.xuetu.assessment.dto.PaperView;
import cn.xuetu.assessment.service.ExamService;
import cn.xuetu.assistant.dto.ActionCard;
import cn.xuetu.assistant.service.StaffActionRegistry;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.instructor.application.TeacherPortalFacade;
import cn.xuetu.instructor.service.InstructorService;
import cn.xuetu.resource.service.CourseResourceService;
import cn.xuetu.teaching.dto.AssignmentInput;
import jakarta.validation.Validator;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class StaffActionRegistryImpl implements StaffActionRegistry {
    private final AuthService auth;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final Validator validator;
    private final CatalogService catalog;
    private final ExamService exams;
    private final InstructorService instructors;
    private final TeacherPortalFacade teacher;
    private final CourseResourceService resources;

    public StaffActionRegistryImpl(
            AuthService auth,
            StringRedisTemplate redis,
            ObjectMapper json,
            Validator validator,
            CatalogService catalog,
            ExamService exams,
            InstructorService instructors,
            TeacherPortalFacade teacher,
            CourseResourceService resources) {
        this.auth = auth;
        this.redis = redis;
        this.json = json;
        this.validator = validator;
        this.catalog = catalog;
        this.exams = exams;
        this.instructors = instructors;
        this.teacher = teacher;
        this.resources = resources;
    }

    private record Command(
            String role,
            String type,
            long id,
            long target,
            String title,
            String content,
            String deadline,
            int score) {}

    @Override
    public ActionCard publishExam(long account, long paperId) {
        require(account, "ADMIN");
        var paper = paper(paperId);
        if (!"DRAFT".equals(paper.paper().status)) {
            throw ApiException.conflict("仅草稿试卷可发布");
        }
        return store(
                account,
                new Command("ADMIN", "ADMIN_PUBLISH_EXAM", paperId, 0, null, null, null, 0),
                "确认发布试卷",
                paper.paper().title + " · " + paper.className());
    }

    @Override
    public ActionCard assignInstructor(long account, long instructorId, long classId) {
        require(account, "ADMIN");
        var training = catalog.classView(classId);
        var available =
                instructors.list().stream()
                        .filter(i -> i.id() == instructorId)
                        .findFirst()
                        .orElseThrow(() -> ApiException.missing("讲师不存在"));
        if (!"ACTIVE".equals(available.status()) || "ENDED".equals(training.status())) {
            throw ApiException.conflict("讲师或班级当前不可分配");
        }
        if (instructors.list().stream()
                .flatMap(i -> i.classes().stream())
                .anyMatch(c -> c.id() == classId)) {
            throw ApiException.conflict("班级已有讲师，请通过管理页面调整");
        }
        return store(
                account,
                new Command(
                        "ADMIN",
                        "ADMIN_ASSIGN_INSTRUCTOR",
                        instructorId,
                        classId,
                        null,
                        null,
                        null,
                        0),
                "确认分配讲师",
                available.displayName() + " → " + training.name());
    }

    @Override
    public ActionCard createAssignment(
            long account,
            long classId,
            String title,
            String instructions,
            String deadline,
            int maxScore) {
        require(account, "TEACHER");
        instructors.requireClass(account, classId);
        var input = assignment(classId, title, instructions, deadline, maxScore);
        var training = catalog.classView(classId);
        if (!input.deadline().isAfter(LocalDateTime.now())
                || input.deadline().toLocalDate().isBefore(training.startDate())
                || input.deadline().toLocalDate().isAfter(training.endDate())) {
            throw ApiException.bad("作业截止时间必须在未来且属于班级教学日期");
        }
        return store(
                account,
                new Command(
                        "TEACHER",
                        "TEACHER_CREATE_ASSIGNMENT",
                        classId,
                        0,
                        input.title(),
                        input.instructions(),
                        input.deadline().toString(),
                        maxScore),
                "确认布置作业",
                training.name()
                        + " · "
                        + title
                        + " · 截止 "
                        + input.deadline()
                        + " · 满分 "
                        + maxScore
                        + "\n"
                        + instructions);
    }

    @Override
    public ActionCard gradeSubmission(
            long account, long classId, long submissionId, int score, String feedback) {
        require(account, "TEACHER");
        var plan = teacher.classDetail(account, classId).plan();
        var submission =
                plan.submissions().stream()
                        .filter(s -> s.submission().id == submissionId)
                        .findFirst()
                        .orElseThrow(() -> ApiException.missing("本班不存在该作业提交"));
        var assignment =
                plan.assignments().stream()
                        .filter(a -> a.id.equals(submission.submission().assignmentId))
                        .findFirst()
                        .orElseThrow(() -> ApiException.missing("作业不存在"));
        if (score < 0
                || score > assignment.maxScore
                || feedback == null
                || feedback.isBlank()
                || feedback.length() > 2000) {
            throw ApiException.bad("请明确提供有效分数和批改意见");
        }
        return store(
                account,
                new Command(
                        "TEACHER",
                        "TEACHER_GRADE",
                        submissionId,
                        classId,
                        null,
                        feedback,
                        null,
                        score),
                "确认批改作业",
                assignment.title
                        + " · "
                        + submission.studentName()
                        + " · "
                        + score
                        + "/"
                        + assignment.maxScore
                        + " 分 · "
                        + feedback);
    }

    @Override
    public ActionCard resourceState(long account, long id, boolean publish) {
        String role = auth.role(account);
        if (!Set.of("ADMIN", "TEACHER").contains(role)) {
            throw forbidden();
        }
        var resource = resources.detail(account, id);
        if (!resource.manageable()) {
            throw forbidden();
        }
        if (publish
                ? !Set.of("DRAFT", "WITHDRAWN").contains(resource.state())
                : !"PUBLISHED".equals(resource.state())) {
            throw ApiException.conflict("资源状态不允许此操作");
        }
        String type = publish ? "STAFF_PUBLISH_RESOURCE" : "STAFF_WITHDRAW_RESOURCE";
        return store(
                account,
                new Command(role, type, id, 0, null, null, null, 0),
                publish ? "确认发布资源" : "确认撤回资源",
                resource.title() + " · " + resource.courseTitle() + " · " + resource.className());
    }

    @Override
    public Object confirm(long account, String role, String token) {
        require(account, role);
        if (!Set.of("ADMIN", "TEACHER").contains(role)) {
            throw forbidden();
        }
        String payload = redis.opsForValue().getAndDelete(key(account, role, token));
        if (payload == null) {
            throw ApiException.conflict("操作卡已失效或不属于当前角色");
        }
        Command command = json.readValue(payload, Command.class);
        require(account, command.role());
        if (!role.equals(command.role())) {
            throw forbidden();
        }
        return switch (command.type()) {
            case "ADMIN_PUBLISH_EXAM" -> {
                require(account, "ADMIN");
                yield exams.publish(command.id());
            }
            case "ADMIN_ASSIGN_INSTRUCTOR" -> {
                require(account, "ADMIN");
                yield instructors.assignUnassigned(command.id(), command.target());
            }
            case "TEACHER_CREATE_ASSIGNMENT" -> {
                require(account, "TEACHER");
                var request =
                        assignment(
                                command.id(),
                                command.title(),
                                command.content(),
                                command.deadline(),
                                command.score());
                if (!request.deadline().isAfter(LocalDateTime.now())) {
                    throw ApiException.conflict("作业截止时间已过");
                }
                yield teacher.saveAssignment(account, command.id(), null, request);
            }
            case "TEACHER_GRADE" -> {
                require(account, "TEACHER");
                yield teacher.grade(account, command.id(), command.score(), command.content());
            }
            case "STAFF_PUBLISH_RESOURCE" -> resources.publish(account, command.id());
            case "STAFF_WITHDRAW_RESOURCE" -> resources.withdraw(account, command.id());
            default -> throw ApiException.bad("不支持的操作");
        };
    }

    private AssignmentInput assignment(
            long classId, String title, String instructions, String deadline, int score) {
        LocalDateTime date;
        try {
            date = LocalDateTime.parse(deadline.replace(' ', 'T'));
        } catch (DateTimeParseException | NullPointerException exception) {
            throw ApiException.bad("请提供明确的截止时间，例如 2027-01-10 18:00");
        }
        AssignmentInput request = new AssignmentInput(classId, title, instructions, date, score);
        if (!validator.validate(request).isEmpty()) {
            throw ApiException.bad("作业信息不完整或超出限制");
        }
        return request;
    }

    private PaperView paper(long id) {
        return exams.papers(null).stream()
                .filter(p -> p.paper().id == id)
                .findFirst()
                .orElseThrow(() -> ApiException.missing("试卷不存在"));
    }

    private ActionCard store(long account, Command command, String label, String description) {
        require(account, command.role());
        String token = UUID.randomUUID().toString();
        redis.opsForValue()
                .set(
                        key(account, command.role(), token),
                        json.writeValueAsString(command),
                        Duration.ofMinutes(10));
        return new ActionCard(token, command.type(), label, description);
    }

    private String key(long account, String role, String token) {
        return "xuetu:staff-action:" + role + ":" + account + ":" + token;
    }

    private void require(long account, String role) {
        if (!role.equals(auth.role(account))) {
            throw forbidden();
        }
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "当前角色无此 AI 操作权限");
    }
}
