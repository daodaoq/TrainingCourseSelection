package cn.xuetu.assistant.tool;

import cn.xuetu.assistant.service.StaffActionRegistry;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.instructor.application.TeacherPortalFacade;
import cn.xuetu.instructor.service.InstructorService;
import cn.xuetu.knowledge.service.KnowledgeService;
import cn.xuetu.resource.service.CourseResourceService;
import java.util.Map;
import org.springframework.ai.tool.annotation.Tool;

public final class TeacherStaffTools {
    private final long account;
    private final StaffToolContext context;
    private final TeacherPortalFacade teacher;
    private final InstructorService instructors;
    private final CourseResourceService resources;
    private final KnowledgeService knowledge;
    private final StaffActionRegistry actions;

    public TeacherStaffTools(
            long account,
            StaffToolContext context,
            TeacherPortalFacade teacher,
            InstructorService instructors,
            CourseResourceService resources,
            KnowledgeService knowledge,
            StaffActionRegistry actions) {
        this.account = account;
        this.context = context;
        this.teacher = teacher;
        this.instructors = instructors;
        this.resources = resources;
        this.knowledge = knowledge;
        this.actions = actions;
    }

    @Tool(description = "查询本人授课工作台，班级数量、在班学员、待批改作业和已排课时")
    public Object teacherOverview() {
        return context.run(
                "讲师工作台",
                () -> {
                    var d = teacher.dashboard(account);
                    return Map.of(
                            "讲师",
                            d.displayName(),
                            "授课班级",
                            d.classCount(),
                            "在班学员",
                            d.studentCount(),
                            "待批改作业",
                            d.pendingAssignments(),
                            "课时数",
                            d.lessonCount());
                });
    }

    @Tool(description = "查询本人授课班级的真实班级 ID、名称、开课日期和学位")
    public Object teacherClasses() {
        return context.run(
                "本人授课班级",
                () ->
                        instructors.myClasses(account).stream()
                                .limit(40)
                                .map(
                                        c ->
                                                Map.of(
                                                        "班级ID",
                                                        c.id(),
                                                        "班级",
                                                        c.name(),
                                                        "课程",
                                                        c.courseTitle(),
                                                        "开课",
                                                        c.startDate(),
                                                        "结课",
                                                        c.endDate(),
                                                        "状态",
                                                        c.status()))
                                .toList());
    }

    @Tool(description = "查看本人授课班级的课时教学计划及作业；必须提供真实班级ID")
    public Object teacherPlan(long classId) {
        return context.run(
                "班级教学计划",
                () -> {
                    var plan = teacher.classDetail(account, classId).plan();
                    return Map.of(
                            "班级",
                            plan.className(),
                            "课时",
                            plan.lessons().stream()
                                    .map(
                                            l ->
                                                    Map.of(
                                                            "课时ID", l.id, "标题", l.title, "开始",
                                                            l.startAt, "结束", l.endAt))
                                    .toList(),
                            "作业",
                            plan.assignments().stream()
                                    .map(
                                            a ->
                                                    Map.of(
                                                            "作业ID",
                                                            a.id,
                                                            "标题",
                                                            a.title,
                                                            "截止",
                                                            a.deadline,
                                                            "满分",
                                                            a.maxScore))
                                    .toList());
                });
    }

    @Tool(description = "查看本人授课班级的报名学员学习进度，不返回联系方式或密码")
    public Object teacherLearning(long classId) {
        return context.run(
                "本班学习进度",
                () ->
                        teacher.classDetail(account, classId).students().stream()
                                .limit(60)
                                .map(
                                        s ->
                                                Map.of(
                                                        "学员",
                                                        s.displayName(),
                                                        "学员ID",
                                                        s.studentId(),
                                                        "进度",
                                                        s.progress(),
                                                        "状态",
                                                        s.learningStatus()))
                                .toList());
    }

    @Tool(description = "查询本人授课班级待批改的作业提交 ID、学员和作业标题，不自动评分")
    public Object teacherSubmissions(long classId) {
        return context.run(
                "本班待批改作业",
                () -> {
                    var plan = teacher.classDetail(account, classId).plan();
                    return plan.submissions().stream()
                            .filter(s -> "SUBMITTED".equals(s.submission().status))
                            .limit(30)
                            .map(
                                    s ->
                                            Map.of(
                                                    "提交ID",
                                                    s.submission().id,
                                                    "学员",
                                                    s.studentName(),
                                                    "作业ID",
                                                    s.submission().assignmentId,
                                                    "提交时间",
                                                    s.submission().submittedAt))
                            .toList();
                });
    }

    @Tool(description = "查询本人授课班级试卷与已提交考试的汇总，不提供未提交试题答案")
    public Object teacherExams(long classId) {
        return context.run(
                "本班考试汇总",
                () ->
                        teacher.classDetail(account, classId).exams().stream()
                                .map(
                                        p ->
                                                Map.of(
                                                        "试卷ID",
                                                        p.paper().id,
                                                        "标题",
                                                        p.paper().title,
                                                        "状态",
                                                        p.paper().status,
                                                        "考试次数",
                                                        p.attempts(),
                                                        "通过次数",
                                                        p.passedAttempts()))
                                .toList());
    }

    @Tool(description = "查询本人授课班级的课程资源及课程通用资料；classId=0 表示全部本人授权资源，只返回授权元数据")
    public Object teacherResources(long classId) {
        return context.run(
                "本班课程资源",
                () -> {
                    if (classId != 0) {
                        instructors.requireClass(account, classId);
                    }
                    return resources
                            .list(
                                    account,
                                    null,
                                    classId == 0 ? null : classId,
                                    null,
                                    null,
                                    null,
                                    new PageQuery(1, 30))
                            .items();
                });
    }

    @Tool(description = "检索官方教学知识库，不访问其他学员私有资料")
    public Object teacherSearchKnowledge(String query) {
        return context.run(
                "官方教学知识", () -> context.addSources(knowledge.search(0, query, 4).hits()));
    }

    @Tool(description = "讲师明确要求布置作业且提供真实班级ID、标题、要求、截止时间(yyyy-MM-dd HH:mm)、满分时，创建待确认操作卡")
    public Object prepareTeacherAssignment(
            long classId, String title, String instructions, String deadline, int maxScore) {
        return context.run(
                "准备布置作业",
                () ->
                        actions.createAssignment(
                                account, classId, title, instructions, deadline, maxScore));
    }

    @Tool(description = "仅当讲师明确给出本班作业提交ID、分数和批改意见时生成确认卡，禁止AI自动评分")
    public Object prepareTeacherGrade(long classId, long submissionId, int score, String feedback) {
        return context.run(
                "准备批改作业",
                () -> actions.gradeSubmission(account, classId, submissionId, score, feedback));
    }

    @Tool(description = "仅针对本人授课班级资源生成发布或撤回确认卡，publish=true 发布，false 撤回")
    public Object prepareTeacherResourceState(long resourceId, boolean publish) {
        return context.run("准备班级资源操作", () -> actions.resourceState(account, resourceId, publish));
    }
}
