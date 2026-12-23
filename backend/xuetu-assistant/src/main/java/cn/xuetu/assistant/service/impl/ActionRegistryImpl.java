package cn.xuetu.assistant.service.impl;

import cn.xuetu.assistant.dto.ActionCard;
import cn.xuetu.assistant.service.ActionRegistry;
import cn.xuetu.assistant.service.StaffActionRegistry;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.CouponPolicy;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.enrollment.service.OrderChangeService;
import cn.xuetu.evaluation.domain.ReviewRules;
import cn.xuetu.evaluation.dto.ReviewRequest;
import cn.xuetu.evaluation.service.ReviewService;
import cn.xuetu.finance.dto.InvoiceApplyRequest;
import cn.xuetu.finance.service.InvoiceService;
import cn.xuetu.learning.service.LearningService;
import cn.xuetu.marketing.service.MarketingService;
import cn.xuetu.support.service.NotificationService;
import cn.xuetu.support.service.SupportService;
import cn.xuetu.teaching.service.TeachingService;
import cn.xuetu.waitlist.service.WaitlistService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ActionRegistryImpl implements ActionRegistry {

    private final StringRedisTemplate redis;
    private final EnrollmentService orders;
    private final LearningService learning;
    private final CatalogService catalog;
    private final WaitlistService waitlist;
    private final TeachingService teaching;
    private final SupportService support;
    private final NotificationService notices;
    private final CouponPolicy coupons;
    private final MarketingService marketing;
    private final InvoiceService invoices;
    private final ReviewService reviews;
    private final AuthService auth;
    private final StaffActionRegistry staff;
    private final OrderChangeService changes;

    public ActionRegistryImpl(
            EnrollmentService orders,
            LearningService learning,
            CatalogService catalog,
            StringRedisTemplate redis,
            WaitlistService waitlist,
            TeachingService teaching,
            SupportService support,
            NotificationService notices,
            CouponPolicy coupons,
            MarketingService marketing,
            InvoiceService invoices,
            ReviewService reviews,
            AuthService auth,
            StaffActionRegistry staff,
            OrderChangeService changes) {
        this.orders = orders;
        this.learning = learning;
        this.catalog = catalog;
        this.redis = redis;
        this.waitlist = waitlist;
        this.teaching = teaching;
        this.support = support;
        this.notices = notices;
        this.coupons = coupons;
        this.marketing = marketing;
        this.invoices = invoices;
        this.reviews = reviews;
        this.auth = auth;
        this.staff = staff;
        this.changes = changes;
    }

    @Override
    public ActionCard prepare(long student, String type, long id, long target) {
        requireStudent(student);
        String label, description;
        switch (type) {
            case "ENROLL" -> {
                var eligible = orders.eligibility(student, id);
                if (!eligible.eligible()) {
                    throw ApiException.conflict(eligible.reason());
                }
                var c = catalog.classView(id);
                label = "确认报名";
                description = c.name() + " · " + c.startDate() + " · ¥" + c.price();
            }
            case "ENROLL_COUPON" -> {
                var eligible = orders.eligibility(student, id);
                if (!eligible.eligible()) {
                    throw ApiException.conflict(eligible.reason());
                }
                var c = catalog.classView(id);
                var quote = coupons.quote(student, c.courseId(), c.price(), target);
                label = "确认优惠报名";
                description =
                        c.name()
                                + " · 原价 ¥"
                                + quote.originalAmount()
                                + " · 优惠 ¥"
                                + quote.discountAmount()
                                + " · 应缴 ¥"
                                + quote.payableAmount();
            }
            case "COUPON_CLAIM" -> {
                var campaign =
                        marketing.campaigns(student).stream()
                                .filter(v -> v.campaign().id == id)
                                .findFirst()
                                .orElseThrow(() -> ApiException.missing("优惠活动不存在"));
                if (!campaign.claimable()) {
                    throw ApiException.conflict("该活动当前不可领取");
                }
                label = "确认领取优惠券";
                description = campaign.campaign().title + " · " + campaign.campaign().description;
            }
            case "PAY" -> {
                var o = orders.detail(student, id);
                if (!o.canPay()) {
                    throw ApiException.conflict("该订单当前不可缴费");
                }
                label = "确认模拟缴费";
                description = o.courseTitle() + " · " + o.orderNo() + " · ¥" + o.amount();
            }
            case "CANCEL" -> {
                var o = orders.detail(student, id);
                if (!o.canCancel()) {
                    throw ApiException.conflict("该订单当前不可取消");
                }
                label = "确认取消报名";
                description = o.courseTitle() + " · " + o.orderNo() + " · 释放学位";
            }
            case "TRANSFER" -> {
                var o = orders.detail(student, id);
                var c =
                        orders.transferOptions(student, id).stream()
                                .filter(x -> x.id() == target)
                                .findFirst()
                                .orElseThrow(() -> ApiException.conflict("目标班级不可转入"));
                label = "确认提交转班申请";
                description = o.className() + " → " + c.name() + " · 等待教务审批";
            }
            case "REFUND" -> {
                var o = orders.detail(student, id);
                if (!o.canRefund()) {
                    throw ApiException.conflict("该订单当前不可退费");
                }
                label = "确认提交退费申请";
                description = o.courseTitle() + " · ¥" + o.amount() + " · 等待教务审批";
            }
            case "PROGRESS" -> {
                var l =
                        learning.list(student).stream()
                                .filter(x -> x.id() == id)
                                .findFirst()
                                .orElseThrow(() -> ApiException.missing("学习档案不存在"));
                if (target < l.progress()
                        || target > 100
                        || l.status().equals("CLOSED")
                        || l.startDate().isAfter(java.time.LocalDate.now())) {
                    throw ApiException.conflict("该学习档案不可更新至此进度");
                }
                label = "确认更新进度";
                description = l.courseTitle() + " · " + l.progress() + "% → " + target + "%";
            }
            case "WAITLIST_JOIN" -> {
                var c = catalog.classView(id);
                if (!c.startDate().isAfter(java.time.LocalDate.now())) {
                    throw ApiException.conflict("该班级已开课");
                }
                label = "确认加入候补";
                description = c.name() + " · 当前剩余 " + c.remaining() + " 席";
            }
            case "WAITLIST_CANCEL", "WAITLIST_CLAIM" -> {
                var w =
                        waitlist.list(student).stream()
                                .filter(x -> x.id() == id)
                                .findFirst()
                                .orElseThrow(() -> ApiException.missing("候补记录不存在"));
                if (type.equals("WAITLIST_CLAIM") && !w.status().equals("OFFERED")) {
                    throw ApiException.conflict("该候补尚不可领取");
                }
                if (type.equals("WAITLIST_CANCEL")
                        && !List.of("WAITING", "OFFERED").contains(w.status())) {
                    throw ApiException.conflict("候补已结束");
                }
                label = type.equals("WAITLIST_CLAIM") ? "确认领取学位" : "确认取消候补";
                description = w.className() + " · 候补 #" + w.id();
            }
            case "FAVORITE", "UNFAVORITE" -> {
                var c = catalog.course(id);
                label = type.equals("FAVORITE") ? "确认收藏课程" : "确认移除收藏";
                description = c.title;
            }
            case "CHECK_IN" -> {
                var l =
                        teaching.tracks(student).stream()
                                .flatMap(t -> t.lessons().stream())
                                .filter(x -> x.lesson().id == id)
                                .findFirst()
                                .orElseThrow(() -> ApiException.missing("课时不存在"));
                if (!l.canCheckIn()) {
                    throw ApiException.conflict("当前课时不可签到");
                }
                label = "确认课时签到";
                description = l.lesson().title;
            }
            case "CERTIFICATE" -> {
                var e = teaching.certificateEligibility(student, id);
                if (!e.eligible()) {
                    throw ApiException.conflict(e.reason());
                }
                label = "确认领取证书";
                description = "学习档案 #" + id + " · " + e.reason();
            }
            case "READ_NOTICES" -> {
                label = "确认标记通知已读";
                description = "当前 " + notices.unread(student) + " 条未读通知";
            }
            default -> throw ApiException.bad("不支持的操作");
        }
        String token = UUID.randomUUID().toString();
        redis.opsForValue()
                .set(key(student, token), type + ":" + id + ":" + target, Duration.ofMinutes(10));
        return new ActionCard(token, type, label, description);
    }

    @Override
    public Object confirm(long student, String token) {
        String role = auth.role(student);
        if (!"STUDENT".equals(role)) {
            return staff.confirm(student, role, token);
        }
        String value = redis.opsForValue().getAndDelete(key(student, token));
        if (value == null) {
            throw ApiException.conflict("操作卡已失效，请重新向助手发起请求");
        }
        String[] p = value.split(":", -1);
        long id = Long.parseLong(p[1]), target = Long.parseLong(p[2]);
        return switch (p[0]) {
            case "ENROLL" -> orders.create(student, id);
            case "ENROLL_COUPON" -> orders.create(student, id, target);
            case "COUPON_CLAIM" -> marketing.claim(student, id);
            case "INVOICE" ->
                    invoices.apply(
                            student,
                            new InvoiceApplyRequest(
                                    id, decode(p[3]), decode(p[4]), decode(p[5]), decode(p[6])));
            case "REVIEW_SUBMIT" ->
                    reviews.submit(
                            student,
                            id,
                            new ReviewRequest(
                                    Long.parseLong(p[3]),
                                    Integer.parseInt(p[4]),
                                    Integer.parseInt(p[5]),
                                    Integer.parseInt(p[6]),
                                    Integer.parseInt(p[7]),
                                    decode(p[9]),
                                    Boolean.parseBoolean(p[8])));
            case "PAY" -> orders.pay(student, id);
            case "CANCEL" -> orders.cancel(student, id);
            case "TRANSFER" -> changes.apply(student, id, "TRANSFER", target, "AI 助手提交申请");
            case "REFUND" -> changes.apply(student, id, "REFUND", null, "AI 助手提交申请");
            case "PROGRESS" -> learning.updateProgress(student, id, Math.toIntExact(target));
            case "WAITLIST_JOIN" -> waitlist.join(student, id);
            case "WAITLIST_CANCEL" -> waitlist.cancel(student, id);
            case "WAITLIST_CLAIM" -> waitlist.claim(student, id);
            case "FAVORITE" -> support.favorite(student, id);
            case "UNFAVORITE" -> support.unfavorite(student, id);
            case "CHECK_IN" -> teaching.checkIn(student, id);
            case "CERTIFICATE" -> teaching.issue(student, id);
            case "READ_NOTICES" -> {
                notices.readAll(student);
                yield Map.of("success", true);
            }
            case "TICKET" ->
                    support.createTicket(student, decode(p[3]), decode(p[4]), decode(p[5]), null);
            case "ASSIGNMENT" -> teaching.submit(student, id, decode(p[3]));
            default -> throw ApiException.bad("不支持的操作");
        };
    }

    @Override
    public ActionCard prepareTicket(long student, String title, String category, String content) {
        requireStudent(student);
        if (title == null
                || title.isBlank()
                || title.length() > 160
                || content == null
                || content.isBlank()
                || content.length() > 5000) {
            throw ApiException.bad("请提供工单标题与咨询内容");
        }
        if (!List.of("课程咨询", "报名订单", "教学服务", "账户问题", "其他").contains(category)) {
            throw ApiException.bad("咨询类别无效");
        }
        return storeText(
                student,
                "TICKET",
                0,
                "确认提交咨询工单",
                title + " · " + category + " · " + content,
                encode(title) + ":" + encode(category) + ":" + encode(content));
    }

    @Override
    public ActionCard prepareAssignment(long student, long id, String content) {
        requireStudent(student);
        var a =
                teaching.tracks(student).stream()
                        .flatMap(t -> t.assignments().stream())
                        .filter(x -> x.assignment().id == id)
                        .findFirst()
                        .orElseThrow(() -> ApiException.missing("作业不存在"));
        if (!a.canSubmit()) {
            throw ApiException.conflict("当前作业不可提交");
        }
        if (content == null || content.isBlank() || content.length() > 20000) {
            throw ApiException.bad("请提供作业内容");
        }
        return storeText(
                student,
                "ASSIGNMENT",
                id,
                "确认提交作业",
                a.assignment().title
                        + " · "
                        + content.substring(0, Math.min(180, content.length())),
                encode(content));
    }

    @Override
    public ActionCard prepareReview(
            long student,
            long courseId,
            int overall,
            int contentRating,
            int instructorRating,
            int serviceRating,
            String comment,
            boolean anonymous) {
        requireStudent(student);
        var eligibility = reviews.eligibility(student, courseId);
        if (!eligibility.eligible()) {
            throw ApiException.conflict(eligibility.reason());
        }
        var request =
                new ReviewRequest(
                        eligibility.recordId(),
                        overall,
                        contentRating,
                        instructorRating,
                        serviceRating,
                        comment,
                        anonymous);
        ReviewRules.validate(request);
        String payload =
                request.recordId()
                        + ":"
                        + overall
                        + ":"
                        + contentRating
                        + ":"
                        + instructorRating
                        + ":"
                        + serviceRating
                        + ":"
                        + anonymous
                        + ":"
                        + encode(comment);
        String description =
                catalog.course(courseId).title
                        + " · 总体 "
                        + overall
                        + " 星 · 内容 "
                        + contentRating
                        + " 星 · 授课 "
                        + instructorRating
                        + " 星 · 服务 "
                        + serviceRating
                        + " 星 · "
                        + (anonymous ? "匿名" : "实名")
                        + " · "
                        + comment;
        return storeText(student, "REVIEW_SUBMIT", courseId, "确认提交课程评价", description, payload);
    }

    @Override
    public ActionCard prepareInvoice(
            long student,
            long orderId,
            String title,
            String titleType,
            String taxNo,
            String email) {
        requireStudent(student);
        var order = orders.detail(student, orderId);
        if (!"PAID".equals(order.status())) {
            throw ApiException.conflict("仅已缴费订单可申请发票");
        }
        if (title == null
                || title.isBlank()
                || title.length() > 180
                || email == null
                || !email.contains("@")
                || email.length() > 120) {
            throw ApiException.bad("请填写发票抬头和有效邮箱");
        }
        if (!List.of("PERSONAL", "COMPANY").contains(titleType)) {
            throw ApiException.bad("发票抬头类型无效");
        }
        if ("COMPANY".equals(titleType) && (taxNo == null || taxNo.isBlank())) {
            throw ApiException.bad("企业发票须填写税号");
        }
        String payload =
                encode(title)
                        + ":"
                        + encode(taxNo == null ? "" : taxNo)
                        + ":"
                        + encode(email)
                        + ":"
                        + encode(titleType);
        return storeText(
                student,
                "INVOICE",
                orderId,
                "确认发票申请",
                order.courseTitle() + " · " + title + " · ¥" + order.amount() + " · " + email,
                payload);
    }

    private ActionCard storeText(
            long student, String type, long id, String label, String description, String payload) {
        String token = UUID.randomUUID().toString();
        redis.opsForValue()
                .set(
                        key(student, token),
                        type + ":" + id + ":0:" + payload,
                        Duration.ofMinutes(10));
        return new ActionCard(token, type, label, description);
    }

    private static String encode(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String text) {
        return new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8);
    }

    private void requireStudent(long account) {
        if (!"STUDENT".equals(auth.role(account))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "该操作仅学员可使用");
        }
    }

    private String key(long student, String token) {
        return "xuetu:action:" + student + ":" + token;
    }
}
