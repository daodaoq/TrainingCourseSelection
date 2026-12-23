package cn.xuetu.enrollment.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.entity.OrderChangeRequest;
import cn.xuetu.enrollment.entity.OrderEvent;
import cn.xuetu.enrollment.mapper.OrderChangeMapper;
import cn.xuetu.enrollment.mapper.OrderEventMapper;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.enrollment.service.OrderChangeService;
import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.service.EventOutbox;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderChangeServiceImpl implements OrderChangeService {
    private final OrderChangeMapper changes;
    private final StudentMapper students;
    private final AuthService auth;
    private final EnrollmentService orders;
    private final NotificationPublisher notifications;
    private final OrderEventMapper events;
    private final EventOutbox outbox;

    public OrderChangeServiceImpl(
            OrderChangeMapper changes,
            StudentMapper students,
            AuthService auth,
            EnrollmentService orders,
            NotificationPublisher notifications,
            OrderEventMapper events,
            EventOutbox outbox) {
        this.changes = changes;
        this.students = students;
        this.auth = auth;
        this.orders = orders;
        this.notifications = notifications;
        this.events = events;
        this.outbox = outbox;
    }

    private void requireRole(long account, String role) {
        if (!role.equals(auth.role(account))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无权执行此订单审批操作");
        }
    }

    private String text(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        if (value.length() > 500) {
            throw ApiException.bad("说明不得超过 500 字符");
        }
        return value.strip();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderChangeRequest apply(
            long account, long orderId, String type, Long target, String reason) {
        requireRole(account, "STUDENT");
        students.lock(account);
        var order = orders.detail(account, orderId);
        if (changes.selectCount(
                        new QueryWrapper<OrderChangeRequest>().eq("pending_order_id", orderId))
                > 0) {
            throw ApiException.conflict("该订单已有待审批申请");
        }
        if (!List.of("TRANSFER", "REFUND").contains(type)) {
            throw ApiException.bad("未知申请类型");
        }
        if (!order.canRefund()) {
            throw ApiException.conflict("仅未开课的已缴费订单可提交申请");
        }
        OrderChangeRequest row = new OrderChangeRequest();
        if ("TRANSFER".equals(type)) {
            var destination =
                    orders.transferOptions(account, orderId).stream()
                            .filter(c -> c.id().equals(target))
                            .findFirst()
                            .orElseThrow(() -> ApiException.conflict("所选目标班级当前不可转入"));
            row.targetClassId = destination.id();
            row.targetClassName = destination.name();
        }
        row.orderId = orderId;
        row.studentId = account;
        row.pendingOrderId = orderId;
        row.changeType = type;
        row.sourceClassId = order.classId();
        row.courseTitle = order.courseTitle();
        row.sourceClassName = order.className();
        row.orderNo = order.orderNo();
        row.amount = order.amount();
        row.studentName = students.selectById(account).displayName;
        row.reason = text(reason, "学员提交申请");
        row.status = "PENDING";
        row.createdAt = LocalDateTime.now();
        changes.insert(row);
        event(row, "CHANGE_REQUESTED", "学员提交" + changeLabel(row) + "申请 #" + row.id);
        notifications.publish(
                account,
                "ORDER_CHANGE",
                "报名变更申请已提交",
                row.courseTitle + " · 等待教务审批",
                "/orders/changes");
        return row;
    }

    @Override
    public List<OrderChangeRequest> mine(long account) {
        requireRole(account, "STUDENT");
        return changes.selectList(
                new QueryWrapper<OrderChangeRequest>()
                        .eq("student_id", account)
                        .orderByDesc("created_at", "id"));
    }

    @Override
    public PageResult<OrderChangeRequest> queue(long account, String status, PageQuery page) {
        requireRole(account, "ADMIN");
        var query = new QueryWrapper<OrderChangeRequest>();
        if (status != null && !status.isBlank()) {
            if (!List.of("PENDING", "APPROVED", "REJECTED", "WITHDRAWN").contains(status)) {
                throw ApiException.bad("审批状态无效");
            }
            query.eq("status", status);
        }
        long total = changes.selectCount(query);
        var items =
                changes.selectList(
                        query.orderByDesc("created_at", "id")
                                .last("LIMIT " + page.size() + " OFFSET " + page.offset()));
        return PageResult.of(items, total, page);
    }

    private OrderChangeRequest lockPending(long id, Long owner) {
        var original = changes.selectById(id);
        if (original == null || (owner != null && !owner.equals(original.studentId))) {
            throw ApiException.missing("申请不存在");
        }
        // Keep the same account lock order as all enrollment mutations.
        students.lock(original.studentId);
        var row = changes.lock(id);
        if (row == null || !"PENDING".equals(row.status)) {
            throw ApiException.conflict("申请已经处理");
        }
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderChangeRequest review(long account, long id, String decision, String note) {
        requireRole(account, "ADMIN");
        if (!List.of("APPROVE", "REJECT").contains(decision)) {
            throw ApiException.bad("审批决定无效");
        }
        var row = lockPending(id, null);
        String review = text(note, "");
        if ("REJECT".equals(decision) && review.isBlank()) {
            throw ApiException.bad("驳回时请填写原因");
        }
        if ("APPROVE".equals(decision)) {
            var order = orders.detail(row.studentId, row.orderId);
            if (!order.classId().equals(row.sourceClassId)) {
                throw ApiException.conflict("原订单班级已发生变化，请驳回并重新申请");
            }
            if ("TRANSFER".equals(row.changeType)) {
                orders.transfer(row.studentId, row.orderId, row.targetClassId);
            } else {
                orders.refund(row.studentId, row.orderId);
            }
            row.status = "APPROVED";
        } else {
            row.status = "REJECTED";
        }
        finish(row, account, review);
        event(
                row,
                "APPROVED".equals(row.status) ? "CHANGE_APPROVED" : "CHANGE_REJECTED",
                changeLabel(row)
                        + "申请 #"
                        + row.id
                        + ("APPROVED".equals(row.status) ? " 审批通过" : " 已驳回"));
        notifications.publish(
                row.studentId,
                "ORDER_CHANGE",
                "APPROVED".equals(row.status) ? "报名变更审批通过" : "报名变更申请被驳回",
                row.courseTitle + (review.isEmpty() ? "" : " · " + review),
                "/orders/changes");
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderChangeRequest withdraw(long account, long id) {
        requireRole(account, "STUDENT");
        var row = lockPending(id, account);
        row.status = "WITHDRAWN";
        finish(row, null, "学员撤回");
        event(row, "CHANGE_WITHDRAWN", "学员撤回" + changeLabel(row) + "申请 #" + row.id);
        return row;
    }

    private String changeLabel(OrderChangeRequest row) {
        return "TRANSFER".equals(row.changeType) ? "转班" : "退费";
    }

    private void event(OrderChangeRequest row, String type, String description) {
        OrderEvent event = new OrderEvent();
        event.orderId = row.orderId;
        event.eventType = type;
        event.description = description;
        event.createdAt = LocalDateTime.now();
        events.insert(event);
        outbox.publish(EventRoutes.ORDER_INDEX, event.id);
    }

    private void finish(OrderChangeRequest row, Long reviewer, String note) {
        row.pendingOrderId = null;
        row.reviewerId = reviewer;
        row.reviewNote = note;
        row.reviewedAt = LocalDateTime.now();
        changes.update(
                null,
                new UpdateWrapper<OrderChangeRequest>()
                        .eq("id", row.id)
                        .set("status", row.status)
                        .set("pending_order_id", null)
                        .set("reviewer_id", reviewer)
                        .set("review_note", note)
                        .set("reviewed_at", row.reviewedAt));
    }
}
