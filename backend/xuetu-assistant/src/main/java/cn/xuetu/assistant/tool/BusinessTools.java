package cn.xuetu.assistant.tool;

import cn.xuetu.assistant.dto.ActionCard;
import cn.xuetu.assistant.dto.ToolEvent;
import cn.xuetu.assistant.service.ActionRegistry;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.knowledge.dto.KnowledgeHit;
import cn.xuetu.knowledge.service.KnowledgeService;
import cn.xuetu.learning.service.LearningService;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

public class BusinessTools {
    private final long student;
    private final CatalogService catalog;
    private final EnrollmentService orders;
    private final LearningService learning;
    private final KnowledgeService knowledge;
    private final ActionRegistry registry;
    private final List<ActionCard> cards = new ArrayList<>();
    private final Set<String> trace = new LinkedHashSet<>();
    private final List<KnowledgeHit> sources = new ArrayList<>();

    public BusinessTools(
            long student,
            CatalogService catalog,
            EnrollmentService orders,
            LearningService learning,
            KnowledgeService knowledge,
            ActionRegistry registry) {
        this.student = student;
        this.catalog = catalog;
        this.orders = orders;
        this.learning = learning;
        this.knowledge = knowledge;
        this.registry = registry;
    }

    private final List<ToolEvent> events = new ArrayList<>();

    Object run(String name, Supplier<Object> call) {
        trace.add(name);
        long started = System.nanoTime();
        boolean success = false;
        try {
            Object result = call.get();
            success = true;
            return result;
        } catch (ApiException e) {
            return Map.of("error", e.getMessage());
        } finally {
            events.add(new ToolEvent(name, success, (System.nanoTime() - started) / 1_000_000));
        }
    }

    @Tool(description = "按中文关键词、分类和难度查询职业培训课程，空字符串代表全部，返回真实课程ID、费用、课时、简介")
    public Object searchCourses(
            @ToolParam(description = "关键词，如 Python，留空表示全部") String keyword,
            @ToolParam(description = "分类，留空不限") String category,
            @ToolParam(description = "入门、进阶或留空") String level) {
        return run("课程搜索", () -> catalog.search(keyword, category, level));
    }

    @Tool(description = "查询指定课程的详细介绍、适合人群、教学大纲与价格")
    public Object courseDetails(@ToolParam(description = "课程ID") long courseId) {
        return run("课程详情", () -> catalog.course(courseId));
    }

    @Tool(description = "根据用户的职业目标或零基础需求推荐课程，先按关键词检索，没有匹配时返回全部供选择")
    public Object recommendCourses(@ToolParam(description = "技能或岗位关键词") String interest) {
        return run(
                "课程推荐",
                () -> {
                    var result = catalog.search(interest, null, null);
                    return result.isEmpty() ? catalog.search(null, null, null) : result;
                });
    }

    @Tool(
            description =
                    "查询课程开班计划、真实剩余学位、开课日期、教师和上课形式。courseId=0 查询全部课程；format为空不限。onlyOpen为true仅返回可报名班级")
    public Object listClasses(long courseId, String format, boolean onlyOpen) {
        return run(
                "开班与余位",
                () ->
                        catalog.plans(
                                courseId == 0 ? null : courseId,
                                format,
                                onlyOpen ? "OPEN" : null,
                                null));
    }

    @Tool(description = "详细对比两个班级的时间、费用、学位和地点")
    public Object compareClasses(long firstClassId, long secondClassId) {
        return run(
                "班级比较",
                () -> List.of(catalog.classView(firstClassId), catalog.classView(secondClassId)));
    }

    @Tool(description = "验证当前登录学员是否能报名指定班级，包括重复课程、已开课和满班检查")
    public Object checkEnrollment(long classId) {
        return run("报名资格", () -> orders.eligibility(student, classId));
    }

    @Tool(description = "查询当前学员自己的报名记录，status为空查询全部，PENDING待缴费、PAID已缴费、REFUNDED已退费、CANCELLED已取消")
    public Object myOrders(String status) {
        return run("报名记录", () -> orders.list(student, status));
    }

    @Tool(description = "查询当前学员某条订单详细信息、可办理操作和事件记录，参数为订单数字ID")
    public Object orderDetail(long orderId) {
        return run("订单详情", () -> orders.detail(student, orderId));
    }

    @Tool(description = "查询已缴费未开课订单可转入的同课程班级")
    public Object transferOptions(long orderId) {
        return run("转班候选", () -> orders.transferOptions(student, orderId));
    }

    @Tool(description = "检查订单是否可以退款及退款金额，只能查询当前学员自己的订单")
    public Object refundEligibility(long orderId) {
        return run(
                "退费资格",
                () -> {
                    var o = orders.detail(student, orderId);
                    return Map.of(
                            "eligible",
                            o.canRefund(),
                            "amount",
                            o.amount(),
                            "status",
                            o.status(),
                            "startDate",
                            o.startDate(),
                            "orderId",
                            o.id());
                });
    }

    @Tool(description = "查询当前学员学习档案、进度和教学计划")
    public Object myLearning() {
        return run("学习档案", () -> learning.list(student));
    }

    @Tool(description = "检索培训知识库中的服务规则、学习指南和个人资料，返回文档来源和真实内容")
    public Object searchKnowledge(String question) {
        return run(
                "RAG 知识检索",
                () -> {
                    var r = knowledge.search(student, question, 4);
                    sources.addAll(r.hits());
                    return r;
                });
    }

    Object prepare(String name, String type, long id, long target) {
        return run(
                name,
                () -> {
                    var card = registry.prepare(student, type, id, target);
                    cards.add(card);
                    return Map.of(
                            "status",
                            "WAITING_CONFIRMATION",
                            "operation",
                            card.label(),
                            "detail",
                            card.description());
                });
    }

    Object textCard(String name, Supplier<ActionCard> action) {
        return run(
                name,
                () -> {
                    var card = action.get();
                    cards.add(card);
                    return Map.of(
                            "status",
                            "WAITING_CONFIRMATION",
                            "operation",
                            card.label(),
                            "detail",
                            card.description());
                });
    }

    @Tool(description = "学员明确要求报名某个班级时，生成待确认报名卡。必须有真实班级ID，用户点击后才会下单")
    public Object prepareEnrollment(long classId) {
        return prepare("生成报名操作", "ENROLL", classId, 0);
    }

    @Tool(description = "学员明确要求缴费时生成模拟缴费卡，必须有真实待缴费订单数字ID")
    public Object preparePayment(long orderId) {
        return prepare("生成缴费操作", "PAY", orderId, 0);
    }

    @Tool(description = "学员明确要求取消待缴费报名时生成取消卡，必须有真实订单数字ID")
    public Object prepareCancel(long orderId) {
        return prepare("生成取消操作", "CANCEL", orderId, 0);
    }

    @Tool(description = "学员明确要求将订单转至指定目标班级时生成转班审批申请确认卡，必须先查看可转班级并核对ID，教务批准后才转班")
    public Object prepareTransfer(long orderId, long targetClassId) {
        return prepare("生成转班操作", "TRANSFER", orderId, targetClassId);
    }

    @Tool(description = "学员明确要求退费时生成模拟全额退费审批申请确认卡，必须有真实已缴费订单数字ID，教务批准后才退费")
    public Object prepareRefund(long orderId) {
        return prepare("生成退费操作", "REFUND", orderId, 0);
    }

    @Tool(description = "学员明确要求修改自己的学习进度时生成确认卡，recordId是学习档案ID，progress是0至100的整数")
    public Object prepareProgress(long recordId, int progress) {
        return prepare("生成进度更新", "PROGRESS", recordId, progress);
    }

    public List<ActionCard> actions() {
        return List.copyOf(cards);
    }

    public List<KnowledgeHit> sources() {
        return List.copyOf(sources);
    }

    public void addSources(List<KnowledgeHit> results) {
        sources.addAll(results);
    }

    public void markTool(String name) {
        trace.add(name);
    }

    public List<String> traces() {
        return List.copyOf(trace);
    }

    public List<ToolEvent> collectedEvents() {
        List<ToolEvent> result = new ArrayList<>(events);
        for (String name : trace) {
            if (result.stream().noneMatch(event -> event.name().equals(name))) {
                result.add(new ToolEvent(name, true, 0));
            }
        }
        return List.copyOf(result);
    }
}
