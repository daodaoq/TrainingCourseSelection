package cn.xuetu.assistant.tool;

import cn.xuetu.assessment.service.ExamService;
import cn.xuetu.assistant.service.ActionRegistry;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.CouponPolicy;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.finance.dto.TransactionView;
import cn.xuetu.finance.service.FinanceService;
import cn.xuetu.finance.service.InvoiceService;
import cn.xuetu.marketing.service.MarketingService;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.ai.tool.annotation.Tool;

public class OperationsTools {
    private final long student;
    private final BusinessTools parent;
    private final ActionRegistry registry;
    private final CatalogService catalog;
    private final ExamService exams;
    private final MarketingService marketing;
    private final CouponPolicy coupons;
    private final FinanceService finance;
    private final InvoiceService invoices;

    public OperationsTools(
            long student,
            BusinessTools parent,
            ActionRegistry registry,
            CatalogService catalog,
            ExamService exams,
            MarketingService marketing,
            CouponPolicy coupons,
            FinanceService finance,
            InvoiceService invoices) {
        this.student = student;
        this.parent = parent;
        this.registry = registry;
        this.catalog = catalog;
        this.exams = exams;
        this.marketing = marketing;
        this.coupons = coupons;
        this.finance = finance;
        this.invoices = invoices;
    }

    @Tool(description = "查询本人可参加的考试、考试安排及已获得的成绩，不返回考试标准答案")
    public Object myExams() {
        return parent.run("考试安排与成绩", () -> exams.myExams(student));
    }

    @Tool(description = "查询正在开展的优惠券活动、库存和领取资格")
    public Object availableCampaigns() {
        return parent.run("优惠活动", () -> marketing.campaigns(student));
    }

    @Tool(description = "查询本人优惠券包、使用状态与有效期")
    public Object myCoupons() {
        return parent.run("个人券包", () -> marketing.myCoupons(student));
    }

    @Tool(description = "查询指定课程可使用的个人优惠券")
    public Object eligibleCoupons(long courseId) {
        return parent.run("课程可用优惠券", () -> marketing.eligibleCoupons(student, courseId));
    }

    @Tool(description = "根据真实班级 ID 与个人优惠券 ID 试算原价、折扣和应缴金额，不产生订单")
    public Object quoteEnrollment(long classId, long couponId) {
        return parent.run(
                "优惠试算",
                () -> {
                    var c = catalog.classView(classId);
                    return coupons.quote(
                            student, c.courseId(), c.price(), couponId == 0 ? null : couponId);
                });
    }

    @Tool(description = "明确要求领取指定活动优惠券时，生成确认卡，campaignId 为优惠活动编号")
    public Object prepareClaimCoupon(long campaignId) {
        return parent.prepare("生成优惠券领取", "COUPON_CLAIM", campaignId, 0);
    }

    @Tool(description = "明确要求使用指定个人优惠券报名时，生成优惠报名确认卡")
    public Object prepareDiscountEnrollment(long classId, long couponId) {
        return parent.prepare("生成优惠报名", "ENROLL_COUPON", classId, couponId);
    }

    @Tool(description = "查询本人累计模拟缴费、退款、净消费与开票统计")
    public Object myFinanceSummary() {
        return parent.run("个人账单汇总", () -> finance.summary(student));
    }

    @Tool(description = "查询本人近期的模拟交易流水；type 为 PAYMENT、REFUND 或空字符串")
    public Object myTransactions(String type) {
        return parent.run(
                "交易流水",
                () -> finance.transactions(student, type, null, null, null, new PageQuery(1, 10)));
    }

    @Tool(description = "查询本人模拟发票申请和审核状态")
    public Object myInvoices() {
        return parent.run("发票记录", () -> invoices.myInvoices(student));
    }

    @Tool(description = "明确要求为已缴费订单开模拟发票时生成确认卡。titleType 为 PERSONAL 或 COMPANY，企业须提供税号，邮箱必填")
    public Object prepareInvoice(
            long orderId, String title, String titleType, String taxNo, String email) {
        return parent.textCard(
                "生成发票申请",
                () -> registry.prepareInvoice(student, orderId, title, titleType, taxNo, email));
    }

    public String local(String question) {
        String q = question.toLowerCase(Locale.ROOT);
        if (q.contains("考试") || q.contains("测验") || q.contains("试卷") || q.contains("成绩")) {
            myExams();
            var list = exams.myExams(student);
            if (list.isEmpty()) {
                return "当前没有已发布的考试。";
            }
            StringBuilder result = new StringBuilder("你的考试安排：\n");
            for (var exam : list) {
                result.append("- **")
                        .append(exam.title())
                        .append("** · ")
                        .append(exam.className())
                        .append(" · ")
                        .append(exam.durationMinutes())
                        .append(" 分钟 · 及格 ")
                        .append(exam.passScore())
                        .append(" 分\n");
                for (var attempt : exam.attempts()) {
                    result.append("  - 第 ")
                            .append(attempt.attemptNo())
                            .append(" 次：")
                            .append(
                                    attempt.score() == null
                                            ? attempt.status()
                                            : attempt.score() + " 分")
                            .append("\n");
                }
            }
            return result.append("\n请在考试中心独立作答。").toString();
        }
        if (q.contains("优惠券") || q.contains("领券") || q.contains("折扣") || q.contains("优惠报名")) {
            Long classId = id(q, "(?:班级|班号)\\s*[#：:]?\\s*(\\d+)");
            Long couponId = id(q, "优惠券\\s*[#：:]?\\s*(\\d+)");
            if (q.contains("报名") && classId != null && couponId != null) {
                return prepared(prepareDiscountEnrollment(classId, couponId));
            }
            Long campaignId = id(q, "(?:活动|领取)\\s*[#：:]?\\s*(\\d+)");
            if ((q.contains("领取") || q.contains("领券")) && campaignId != null) {
                return prepared(prepareClaimCoupon(campaignId));
            }
            if (q.contains("我的") || q.contains("券包") || q.contains("已领")) {
                myCoupons();
                var list = marketing.myCoupons(student);
                return list.isEmpty()
                        ? "个人券包暂无优惠券。"
                        : "你的优惠券：\n"
                                + String.join(
                                        "\n",
                                        list.stream()
                                                .map(
                                                        c ->
                                                                "- 优惠券 #"
                                                                        + c.id()
                                                                        + " "
                                                                        + c.title()
                                                                        + " · "
                                                                        + c.status())
                                                .toList());
            }
            if (classId != null && couponId != null) {
                Object result = quoteEnrollment(classId, couponId);
                return "优惠试算结果：" + result;
            }
            availableCampaigns();
            var list = marketing.campaigns(student);
            return list.isEmpty()
                    ? "暂无优惠活动。"
                    : "当前优惠活动：\n"
                            + String.join(
                                    "\n",
                                    list.stream()
                                            .map(
                                                    c ->
                                                            "- 活动 #"
                                                                    + c.campaign().id
                                                                    + " **"
                                                                    + c.campaign().title
                                                                    + "** · "
                                                                    + c.campaign().description
                                                                    + " · 剩余 "
                                                                    + c.remaining()
                                                                    + " 张")
                                            .toList())
                            + "\n你可以告诉我“领取活动 #1”。";
        }
        if (q.contains("发票") || q.contains("开票")) {
            if ((q.contains("申请") || q.contains("帮我") || q.contains("开票")) && !q.contains("怎么")) {
                Long orderId = id(q, "订单\\s*[#：:]?\\s*(\\d+)");
                String title = capture(question, "抬头[：:]\\s*(.+?)(?=\\s*邮箱[：:]|\\s*税号[：:]|$)");
                String email = capture(question, "邮箱[：:]\\s*([^\\s，。]+)");
                String taxNo = capture(question, "税号[：:]\\s*([^\\s，。]+)");
                if (orderId != null && title != null && email != null) {
                    return prepared(
                            prepareInvoice(
                                    orderId,
                                    title,
                                    taxNo == null ? "PERSONAL" : "COMPANY",
                                    taxNo == null ? "" : taxNo,
                                    email));
                }
                return "请提供订单编号、发票抬头和接收邮箱，例如：申请发票 订单 #2 抬头：林小满 邮箱：student@example.com。企业发票请附税号。";
            }
            myInvoices();
            var list = invoices.myInvoices(student);
            return list.isEmpty()
                    ? "暂无发票申请。"
                    : "你的发票记录：\n"
                            + String.join(
                                    "\n",
                                    list.stream()
                                            .map(
                                                    i ->
                                                            "- "
                                                                    + i.courseTitle()
                                                                    + " · "
                                                                    + i.invoice().invoiceTitle
                                                                    + " · "
                                                                    + i.invoice().status)
                                            .toList());
        }
        if (q.contains("流水") || q.contains("缴费记录") || q.contains("退款记录")) {
            String type = q.contains("退款") ? "REFUND" : q.contains("缴费") ? "PAYMENT" : "";
            Object result = myTransactions(type);
            if (!(result instanceof PageResult<?> page)) {
                return result instanceof Map<?, ?> error
                        ? String.valueOf(error.get("error"))
                        : "暂时无法查询交易流水。";
            }
            if (page.items().isEmpty()) {
                return "暂无符合条件的模拟交易流水。";
            }
            StringBuilder lines = new StringBuilder("你的模拟交易流水（最近 10 笔）：\n");
            for (Object item : page.items()) {
                if (item instanceof TransactionView view) {
                    var transaction = view.transaction();
                    lines.append("- ")
                            .append(view.courseTitle())
                            .append(" · ")
                            .append("PAYMENT".equals(transaction.type) ? "缴费" : "退款")
                            .append(" ¥")
                            .append(transaction.amount)
                            .append(" · ")
                            .append(transaction.orderNo)
                            .append(" · ")
                            .append(transaction.createdAt.toLocalDate())
                            .append("\n");
                }
            }
            return lines.toString();
        }
        if (q.contains("账单") || q.contains("财务")) {
            myFinanceSummary();
            var summary = finance.summary(student);
            return "你的模拟账单汇总：\n- 累计缴费：¥"
                    + summary.totalPayment()
                    + "\n- 累计退款：¥"
                    + summary.totalRefund()
                    + "\n- 净支出：¥"
                    + summary.netRevenue();
        }
        return null;
    }

    private String prepared(Object result) {
        if (result instanceof Map<?, ?> map && map.containsKey("error")) {
            return String.valueOf(map.get("error"));
        }
        return "已生成待确认操作，请核对信息并点击确认。";
    }

    private Long id(String text, String regex) {
        var matcher = Pattern.compile(regex).matcher(text);
        try {
            return matcher.find() ? Long.parseLong(matcher.group(1)) : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String capture(String text, String regex) {
        var m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1).strip() : null;
    }
}
