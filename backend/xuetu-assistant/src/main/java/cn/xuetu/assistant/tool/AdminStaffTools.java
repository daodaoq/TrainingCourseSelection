package cn.xuetu.assistant.tool;

import cn.xuetu.assessment.service.ExamService;
import cn.xuetu.assistant.service.StaffActionRegistry;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.finance.service.FinanceService;
import cn.xuetu.instructor.service.InstructorService;
import cn.xuetu.knowledge.service.KnowledgeService;
import cn.xuetu.resource.service.CourseResourceService;
import java.util.Map;
import org.springframework.ai.tool.annotation.Tool;

public final class AdminStaffTools {
    private final long account;
    private final StaffToolContext context;
    private final CatalogService catalog;
    private final FinanceService finance;
    private final InstructorService instructors;
    private final ExamService exams;
    private final CourseResourceService resources;
    private final KnowledgeService knowledge;
    private final StaffActionRegistry actions;

    public AdminStaffTools(
            long account,
            StaffToolContext context,
            CatalogService catalog,
            FinanceService finance,
            InstructorService instructors,
            ExamService exams,
            CourseResourceService resources,
            KnowledgeService knowledge,
            StaffActionRegistry actions) {
        this.account = account;
        this.context = context;
        this.catalog = catalog;
        this.finance = finance;
        this.instructors = instructors;
        this.exams = exams;
        this.resources = resources;
        this.knowledge = knowledge;
        this.actions = actions;
    }

    @Tool(description = "查询全局教务经营概览、课程班级、学位占用及模拟实收金额")
    public Object adminOverview() {
        return context.run(
                "教务经营概览",
                () -> {
                    var classes = catalog.plans(null, null, null, null);
                    return Map.of(
                            "课程数量",
                            catalog.search(null, null, null).size(),
                            "班级数量",
                            classes.size(),
                            "招生班级",
                            classes.stream().filter(c -> "OPEN".equals(c.status())).count(),
                            "计划学位",
                            classes.stream().mapToInt(c -> c.capacity()).sum(),
                            "已占学位",
                            classes.stream().mapToInt(c -> c.taken()).sum(),
                            "模拟实收",
                            finance.summary(null).netRevenue());
                });
    }

    @Tool(description = "查询课程资料，关键词可为空；包含真实课程 ID、类别、费用与课时")
    public Object adminCourses(String keyword) {
        return context.run(
                "教务课程查询",
                () ->
                        catalog.search(keyword, null, null).stream()
                                .limit(30)
                                .map(
                                        c ->
                                                Map.of(
                                                        "课程ID",
                                                        c.id,
                                                        "课程",
                                                        c.title,
                                                        "分类",
                                                        c.category,
                                                        "价格",
                                                        c.price,
                                                        "学时",
                                                        c.hours))
                                .toList());
    }

    @Tool(description = "查询所有班级的开班安排、余位、讲师；courseId=0 查询全部")
    public Object adminClasses(long courseId) {
        return context.run(
                "教务班级查询",
                () ->
                        catalog.plans(courseId == 0 ? null : courseId, null, null, null).stream()
                                .limit(30)
                                .map(
                                        c ->
                                                Map.of(
                                                        "班级ID",
                                                        c.id(),
                                                        "班级",
                                                        c.name(),
                                                        "课程",
                                                        c.courseTitle(),
                                                        "讲师",
                                                        c.instructor(),
                                                        "开课",
                                                        c.startDate(),
                                                        "剩余学位",
                                                        c.remaining(),
                                                        "状态",
                                                        c.status()))
                                .toList());
    }

    @Tool(description = "查询全局模拟缴费、退款、实收和发票审核数量")
    public Object adminFinance() {
        return context.run(
                "教务财务汇总",
                () -> {
                    var f = finance.summary(null);
                    return Map.of(
                            "模拟缴费",
                            f.totalPayment(),
                            "模拟退款",
                            f.totalRefund(),
                            "实收",
                            f.netRevenue(),
                            "缴费笔数",
                            f.paymentCount(),
                            "退款笔数",
                            f.refundCount(),
                            "待审发票",
                            f.pendingInvoices(),
                            "已开票",
                            f.issuedInvoices());
                });
    }

    @Tool(description = "查看教务管理的讲师账号、专长、当前分配班级；不返回联系方式或凭证")
    public Object adminInstructors() {
        return context.run(
                "讲师分配查询",
                () ->
                        instructors.list().stream()
                                .limit(40)
                                .map(
                                        i ->
                                                Map.of(
                                                        "讲师ID",
                                                        i.id(),
                                                        "讲师",
                                                        i.displayName(),
                                                        "专长",
                                                        i.specialty(),
                                                        "状态",
                                                        i.status(),
                                                        "班级数",
                                                        i.classes().size()))
                                .toList());
    }

    @Tool(description = "查询试卷状态与考试人数，classId=0 表示全部班级")
    public Object adminExams(long classId) {
        return context.run(
                "教务试卷查询",
                () ->
                        exams.papers(classId == 0 ? null : classId).stream()
                                .limit(30)
                                .map(
                                        p ->
                                                Map.of(
                                                        "试卷ID",
                                                        p.paper().id,
                                                        "试卷",
                                                        p.paper().title,
                                                        "班级",
                                                        p.className(),
                                                        "状态",
                                                        p.paper().status,
                                                        "考试次数",
                                                        p.attempts(),
                                                        "通过次数",
                                                        p.passedAttempts()))
                                .toList());
    }

    @Tool(description = "查询课程资源及发布状态，courseId=0 表示所有课程；仅返回元数据")
    public Object adminResources(long courseId) {
        return context.run(
                "教务课程资源",
                () ->
                        resources
                                .list(
                                        account,
                                        courseId == 0 ? null : courseId,
                                        null,
                                        null,
                                        null,
                                        null,
                                        new PageQuery(1, 30))
                                .items());
    }

    @Tool(description = "检索官方知识库，仅返回公开教学规则和来源")
    public Object adminSearchKnowledge(String query) {
        return context.run(
                "官方知识检索", () -> context.addSources(knowledge.search(0, query, 4).hits()));
    }

    @Tool(description = "用户明确要求发布某真实草稿试卷时，生成确认卡；不得直接发布")
    public Object prepareAdminPublishExam(long paperId) {
        return context.run("准备发布试卷", () -> actions.publishExam(account, paperId));
    }

    @Tool(description = "用户明确指定讲师和未分配班级 ID 时生成分配确认卡，禁止覆盖现有讲师")
    public Object prepareAdminAssignInstructor(long instructorId, long classId) {
        return context.run(
                "准备分配讲师", () -> actions.assignInstructor(account, instructorId, classId));
    }

    @Tool(description = "用户明确指定资源 ID 并要求发布或撤回时，生成确认卡；publish=true 发布，false 撤回")
    public Object prepareAdminResourceState(long resourceId, boolean publish) {
        return context.run("准备资源状态变更", () -> actions.resourceState(account, resourceId, publish));
    }
}
