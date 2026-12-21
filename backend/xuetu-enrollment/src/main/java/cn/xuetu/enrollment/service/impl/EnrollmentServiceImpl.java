package cn.xuetu.enrollment.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.entity.TrainingClass;
import cn.xuetu.catalog.mapper.TrainingClassMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.CouponPolicy;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.contract.OrderLedger;
import cn.xuetu.common.contract.SeatQueuePolicy;
import cn.xuetu.common.dto.PriceQuote;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.dto.EnrollmentEligibility;
import cn.xuetu.enrollment.dto.OrderView;
import cn.xuetu.enrollment.entity.EnrollmentOrder;
import cn.xuetu.enrollment.entity.OrderEvent;
import cn.xuetu.enrollment.mapper.OrderEventMapper;
import cn.xuetu.enrollment.mapper.OrderMapper;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.learning.service.LearningService;
import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.service.EventOutbox;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrollmentServiceImpl implements EnrollmentService {
    private final OrderMapper orders;
    private final OrderEventMapper events;
    private final TrainingClassMapper classes;
    private final StudentMapper students;
    private final CatalogService catalog;
    private final LearningService learning;
    private final SeatQueuePolicy queue;
    private final NotificationPublisher notifications;
    private final CouponPolicy coupons;
    private final OrderLedger ledger;
    private final EventOutbox outbox;

    public EnrollmentServiceImpl(
            OrderMapper orders,
            OrderEventMapper events,
            TrainingClassMapper classes,
            StudentMapper students,
            CatalogService catalog,
            LearningService learning,
            SeatQueuePolicy queue,
            NotificationPublisher notifications,
            CouponPolicy coupons,
            OrderLedger ledger,
            EventOutbox outbox) {
        this.orders = orders;
        this.events = events;
        this.classes = classes;
        this.students = students;
        this.catalog = catalog;
        this.learning = learning;
        this.queue = queue;
        this.notifications = notifications;
        this.coupons = coupons;
        this.ledger = ledger;
        this.outbox = outbox;
    }

    private EnrollmentOrder owned(long student, long id) {
        var o = orders.selectById(id);
        if (o == null || o.studentId != student) {
            throw ApiException.missing("报名订单不存在");
        }
        return o;
    }

    @Override
    public OrderView detail(long student, long id) {
        return view(owned(student, id));
    }

    @Override
    public List<OrderView> list(long student, String status) {
        var q = new QueryWrapper<EnrollmentOrder>().eq("student_id", student);
        if (status != null && !status.isBlank()) {
            q.eq("status", status);
        }
        return views(orders.selectList(q.orderByDesc("created_at", "id")));
    }

    @Override
    public Map<Long, OrderView> viewsByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return views(orders.selectByIds(ids)).stream()
                .collect(Collectors.toMap(OrderView::id, Function.identity()));
    }

    private List<OrderView> views(List<EnrollmentOrder> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        var classViews = catalog.classViews(rows.stream().map(o -> o.classId).distinct().toList());
        var prices =
                coupons.orderPrices(
                        rows.stream().collect(Collectors.toMap(o -> o.id, o -> o.amount)));
        var byOrder =
                events
                        .selectList(
                                new QueryWrapper<OrderEvent>()
                                        .in("order_id", rows.stream().map(o -> o.id).toList())
                                        .orderByAsc("created_at", "id"))
                        .stream()
                        .collect(Collectors.groupingBy(event -> event.orderId));
        return rows.stream()
                .map(
                        o ->
                                view(
                                        o,
                                        classViews.get(o.classId),
                                        prices.get(o.id),
                                        byOrder.getOrDefault(o.id, List.of())))
                .toList();
    }

    private OrderView view(EnrollmentOrder o) {
        return view(
                o,
                catalog.classView(o.classId),
                coupons.orderPrice(o.id, o.amount),
                events.selectList(
                        new QueryWrapper<OrderEvent>()
                                .eq("order_id", o.id)
                                .orderByAsc("created_at", "id")));
    }

    private OrderView view(
            EnrollmentOrder o, ClassView c, PriceQuote price, List<OrderEvent> orderEvents) {
        boolean upcoming = c.startDate().isAfter(LocalDate.now()),
                pending = "PENDING".equals(o.status),
                paid = "PAID".equals(o.status);
        return new OrderView(
                o.id,
                o.orderNo,
                o.classId,
                o.courseId,
                c.courseTitle(),
                c.icon(),
                c.color(),
                c.name(),
                c.instructor(),
                c.format(),
                c.schedule(),
                c.startDate(),
                c.endDate(),
                o.amount,
                price,
                o.status,
                o.createdAt,
                o.paidAt,
                o.refundedAt,
                pending && upcoming && o.createdAt.plusHours(48).isAfter(LocalDateTime.now()),
                pending,
                paid && upcoming,
                paid && upcoming,
                orderEvents);
    }

    private boolean hasActive(long student, long course) {
        return orders.selectCount(
                        new QueryWrapper<EnrollmentOrder>()
                                .eq("student_id", student)
                                .eq("course_id", course)
                                .in("status", "PENDING", "PAID"))
                > 0;
    }

    private void checkClass(TrainingClass c) {
        if (c == null) {
            throw ApiException.missing("班级不存在");
        }
        if (!c.startDate.isAfter(LocalDate.now())) {
            throw ApiException.conflict("该班级已经开课");
        }
        if (c.taken >= c.capacity) {
            throw ApiException.conflict("该班级学位已满");
        }
    }

    @Override
    public EnrollmentEligibility eligibility(long student, long classId) {
        try {
            var c = catalog.trainingClass(classId);
            checkClass(c);
            if (hasActive(student, c.courseId)) {
                return new EnrollmentEligibility(false, "您已报名该课程，请查看报名记录");
            }
            String restriction =
                    queue.reservationRestriction(student, classId, c.capacity - c.taken);
            return restriction == null
                    ? new EnrollmentEligibility(true, "有剩余学位，可以报名")
                    : new EnrollmentEligibility(false, restriction);
        } catch (ApiException e) {
            return new EnrollmentEligibility(false, e.getMessage());
        }
    }

    private void event(long order, String type, String description) {
        OrderEvent e = new OrderEvent();
        e.orderId = order;
        e.eventType = type;
        e.description = description;
        e.createdAt = LocalDateTime.now();
        events.insert(e);
        outbox.publish(EventRoutes.ORDER_INDEX, e.id);
        EnrollmentOrder o = orders.selectById(order);
        notifications.publish(
                o.studentId, "ORDER", "报名订单动态", description + " · " + o.orderNo, "/orders");
    }

    @Transactional
    @Override
    public OrderView create(long student, long classId) {
        return create(student, classId, null);
    }

    @Transactional
    @Override
    public OrderView create(long student, long classId, Long couponId) {
        students.lock(student);
        var c = classes.lock(classId);
        checkClass(c);
        if (hasActive(student, c.courseId)) {
            throw ApiException.conflict("您已报名该课程，请查看报名记录");
        }
        queue.checkReservation(student, classId, c.capacity - c.taken);
        var course = catalog.course(c.courseId);
        var quote = coupons.reserve(student, course.id, course.price, couponId);
        c.taken++;
        classes.updateById(c);
        EnrollmentOrder o = new EnrollmentOrder();
        o.orderNo =
                "XT-"
                        + UUID.randomUUID()
                                .toString()
                                .replace("-", "")
                                .substring(0, 16)
                                .toUpperCase(Locale.ROOT);
        o.studentId = student;
        o.classId = classId;
        o.courseId = course.id;
        o.amount = quote.payableAmount();
        o.status = "PENDING";
        o.createdAt = LocalDateTime.now();
        orders.insert(o);
        coupons.bindOrder(o.id, quote);
        queue.reservationCompleted(student, classId, o.id, c.capacity - c.taken);
        event(o.id, "CREATED", "报名订单已创建，已预留学位");
        return view(o);
    }

    @Transactional
    @Override
    public OrderView pay(long student, long orderId) {
        students.lock(student);
        var o = owned(student, orderId);
        if (!"PENDING".equals(o.status)) {
            throw ApiException.conflict("仅待缴费订单可以缴费");
        }
        if (!o.createdAt.plusHours(48).isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("订单已超过 48 小时缴费期限");
        }
        var c = classes.lock(o.classId);
        if (!c.startDate.isAfter(LocalDate.now())) {
            throw ApiException.conflict("班级已经开课，请取消待缴费订单");
        }
        o.status = "PAID";
        o.paidAt = LocalDateTime.now();
        orders.updateById(o);
        learning.createFor(o.id, o.studentId, o.classId);
        coupons.paid(o.id);
        ledger.payment(student, o.id, o.orderNo, o.amount);
        event(o.id, "PAID", "模拟缴费成功，已建立学习档案");
        return view(o);
    }

    @Transactional
    @Override
    public OrderView cancel(long student, long orderId) {
        students.lock(student);
        var o = owned(student, orderId);
        if (!"PENDING".equals(o.status)) {
            throw ApiException.conflict("仅待缴费订单可以取消");
        }
        var c = classes.lock(o.classId);
        release(c);
        o.status = "CANCELLED";
        coupons.release(o.id);
        orders.updateById(o);
        event(o.id, "CANCELLED", "待缴费订单已取消，学位已释放");
        return view(o);
    }

    @Override
    public List<ClassView> transferOptions(long student, long orderId) {
        var o = owned(student, orderId);
        var old = catalog.trainingClass(o.classId);
        if (!"PAID".equals(o.status) || !old.startDate.isAfter(LocalDate.now())) {
            return List.of();
        }
        return catalog.plans(o.courseId, null, "OPEN", null).stream()
                .filter(
                        c ->
                                !c.id().equals(o.classId)
                                        && queue.reservationRestriction(
                                                        student, c.id(), c.remaining())
                                                == null)
                .toList();
    }

    @Transactional
    @Override
    public OrderView transfer(long student, long orderId, long targetId) {
        students.lock(student);
        var o = owned(student, orderId);
        if (!"PAID".equals(o.status) || o.classId == targetId) {
            throw ApiException.conflict("请选择已缴费订单和其他班级");
        }
        long oldId = o.classId;
        TrainingClass first = classes.lock(Math.min(oldId, targetId));
        TrainingClass second = classes.lock(Math.max(oldId, targetId));
        TrainingClass old = oldId < targetId ? first : second,
                target = oldId < targetId ? second : first;
        if (old == null || !old.startDate.isAfter(LocalDate.now())) {
            throw ApiException.conflict("原班级已开课，不能转班");
        }
        checkClass(target);
        if (!target.courseId.equals(o.courseId)) {
            throw ApiException.bad("只能转入同一课程的班级");
        }
        queue.checkReservation(student, targetId, target.capacity - target.taken);
        release(old);
        target.taken++;
        classes.updateById(target);
        queue.reservationCompleted(student, targetId, o.id, target.capacity - target.taken);
        o.classId = targetId;
        orders.updateById(o);
        learning.transfer(o.id, targetId);
        event(o.id, "TRANSFERRED", "由 " + old.name + " 转至 " + target.name);
        return view(o);
    }

    @Transactional
    @Override
    public OrderView refund(long student, long orderId) {
        students.lock(student);
        var o = owned(student, orderId);
        var c = classes.lock(o.classId);
        if (!"PAID".equals(o.status) || !c.startDate.isAfter(LocalDate.now())) {
            throw ApiException.conflict("仅未开课的已缴费订单可以退费");
        }
        release(c);
        o.status = "REFUNDED";
        o.refundedAt = LocalDateTime.now();
        orders.updateById(o);
        learning.close(o.id);
        coupons.release(o.id);
        ledger.refund(student, o.id, o.orderNo, o.amount);
        event(o.id, "REFUNDED", "模拟全额退费 ¥" + o.amount + "，学位已释放");
        return view(o);
    }

    private void release(TrainingClass c) {
        if (c.taken <= 0) {
            throw ApiException.conflict("学位记录异常，请联系教务");
        }
        c.taken--;
        classes.updateById(c);
        queue.seatsChanged(c.id, c.capacity - c.taken);
    }

    @Override
    public List<EnrollmentOrder> expiredCandidates() {
        return orders.selectList(
                new QueryWrapper<EnrollmentOrder>()
                        .eq("status", "PENDING")
                        .le("created_at", LocalDateTime.now().minusHours(48))
                        .orderByAsc("created_at")
                        .last("LIMIT 100"));
    }

    @Transactional
    @Override
    public void expire(long student, long orderId) {
        students.lock(student);
        var o = owned(student, orderId);
        if (!"PENDING".equals(o.status) || o.createdAt.plusHours(48).isAfter(LocalDateTime.now())) {
            return;
        }
        var c = classes.lock(o.classId);
        release(c);
        o.status = "EXPIRED";
        coupons.release(o.id);
        orders.updateById(o);
        event(o.id, "EXPIRED", "超过 48 小时未缴费，订单已自动关闭并释放学位");
    }
}
