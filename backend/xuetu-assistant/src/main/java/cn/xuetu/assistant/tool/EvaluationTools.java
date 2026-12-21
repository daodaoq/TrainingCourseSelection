package cn.xuetu.assistant.tool;

import cn.xuetu.assistant.service.ActionRegistry;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.evaluation.dto.RatingSummary;
import cn.xuetu.evaluation.dto.ReviewEligibility;
import cn.xuetu.evaluation.service.ReviewService;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.ai.tool.annotation.Tool;

public class EvaluationTools {
    private final long student;
    private final BusinessTools parent;
    private final CatalogService catalog;
    private final ReviewService reviews;
    private final ActionRegistry registry;

    public EvaluationTools(
            long student,
            BusinessTools parent,
            CatalogService catalog,
            ReviewService reviews,
            ActionRegistry registry) {
        this.student = student;
        this.parent = parent;
        this.catalog = catalog;
        this.reviews = reviews;
        this.registry = registry;
    }

    @Tool(description = "查看指定真实课程 ID 的公开评价统计、四项平均分和星级分布")
    public Object courseRating(long courseId) {
        return parent.run("课程评分统计", () -> reviews.summary(courseId));
    }

    @Tool(description = "查看指定真实课程 ID 最近 5 条已审核公开评价及讲师回复，保护匿名身份")
    public Object recentCourseReviews(long courseId) {
        return parent.run("近期课程评价", () -> reviews.published(courseId, new PageQuery(1, 5)));
    }

    @Tool(description = "查看当前学员自己已提交的课程评价、审核状态及审核反馈")
    public Object myReviews() {
        return parent.run("个人课程评价", () -> reviews.mine(student));
    }

    @Tool(description = "检查本人是否满足指定课程评价资格，返回真实学习档案及已有评价")
    public Object reviewEligibility(long courseId) {
        return parent.run("课程评价资格", () -> reviews.eligibility(student, courseId));
    }

    @Tool(description = "用户明确给出评价课程、总体/内容/授课/服务四项1至5星、真实评价内容和是否匿名时生成待确认评价卡，禁止替用户编造评价内容")
    public Object prepareCourseReview(
            long courseId,
            int overall,
            int contentRating,
            int instructorRating,
            int serviceRating,
            String comment,
            boolean anonymous) {
        return parent.textCard(
                "生成课程评价",
                () ->
                        registry.prepareReview(
                                student,
                                courseId,
                                overall,
                                contentRating,
                                instructorRating,
                                serviceRating,
                                comment,
                                anonymous));
    }

    public String local(String question) {
        if (!question.contains("评价") && !question.contains("评分") && !question.contains("口碑")) {
            return null;
        }
        if (question.contains("我的评价") || question.contains("我的课程评价")) {
            Object result = myReviews();
            if (!(result instanceof java.util.List<?> list)) {
                return String.valueOf(result);
            }
            return list.isEmpty()
                    ? "你还没有提交课程评价。"
                    : "你的课程评价：\n"
                            + String.join(
                                    "\n",
                                    list.stream()
                                            .filter(
                                                    cn.xuetu.evaluation.dto.OwnReview.class
                                                            ::isInstance)
                                            .map(cn.xuetu.evaluation.dto.OwnReview.class::cast)
                                            .map(
                                                    r ->
                                                            "- "
                                                                    + r.courseTitle()
                                                                    + " · "
                                                                    + r.overall()
                                                                    + " 星 · "
                                                                    + status(r.status()))
                                            .toList());
        }
        Long courseId = number(question, "课程\\s*[#：:]?\\s*(\\d+)");
        if (courseId == null) {
            var matched =
                    catalog.search(null, null, null).stream()
                            .filter(c -> question.contains(c.title))
                            .findFirst()
                            .orElse(null);
            if (matched != null) {
                courseId = matched.id;
            }
        }
        if (courseId == null) {
            return "请告诉我课程名称或课程编号，例如：查看课程 #3 的评价。";
        }
        if (question.contains("提交") || question.contains("帮我评价") || question.contains("我要评价")) {
            Long overall = number(question, "总体[：:]?\\s*([1-5])");
            Long content = number(question, "内容[：:]?\\s*([1-5])");
            Long instructor = number(question, "授课[：:]?\\s*([1-5])");
            Long service = number(question, "服务[：:]?\\s*([1-5])");
            var comment = Pattern.compile("评论[：:]\\s*(.+)", Pattern.DOTALL).matcher(question);
            if (overall == null
                    || content == null
                    || instructor == null
                    || service == null
                    || !comment.find()) {
                return "请提供四项评分与真实感受，例如：提交评价 课程 #3 总体5 内容5 授课4 服务5 匿名 评论：课程内容实用，老师耐心讲解。";
            }
            Object result =
                    prepareCourseReview(
                            courseId,
                            overall.intValue(),
                            content.intValue(),
                            instructor.intValue(),
                            service.intValue(),
                            comment.group(1).strip(),
                            !question.contains("不匿名"));
            return result instanceof Map<?, ?> map && map.containsKey("error")
                    ? String.valueOf(map.get("error"))
                    : "已生成课程评价确认卡，请核对评分和内容，确认后提交教务审核。";
        }
        if (question.contains("资格") || question.contains("能评价") || question.contains("能否评价")) {
            Object result = reviewEligibility(courseId);
            return result instanceof ReviewEligibility e ? e.reason() : String.valueOf(result);
        }
        Object result = courseRating(courseId);
        if (!(result instanceof RatingSummary rating)) {
            return String.valueOf(result);
        }
        if (rating.count() == 0) {
            return "这门课程暂时没有已公开评价。";
        }
        return "当前课程评价共 "
                + rating.count()
                + " 条，综合评分 "
                + rating.overall()
                + " / 5。\n内容 "
                + rating.content()
                + " · 授课 "
                + rating.instructor()
                + " · 服务 "
                + rating.service()
                + "。";
    }

    private Long number(String text, String expression) {
        var matcher = Pattern.compile(expression).matcher(text);
        try {
            return matcher.find() ? Long.parseLong(matcher.group(1)) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String status(String value) {
        return switch (value) {
            case "PENDING" -> "待审核";
            case "PUBLISHED" -> "已公开";
            case "REJECTED" -> "已驳回";
            case "HIDDEN" -> "已隐藏";
            default -> value;
        };
    }
}
