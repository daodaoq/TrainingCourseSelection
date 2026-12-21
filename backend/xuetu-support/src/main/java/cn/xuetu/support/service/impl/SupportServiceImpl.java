package cn.xuetu.support.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.support.dto.FavoriteView;
import cn.xuetu.support.dto.TicketMessageView;
import cn.xuetu.support.dto.TicketView;
import cn.xuetu.support.entity.Favorite;
import cn.xuetu.support.entity.Ticket;
import cn.xuetu.support.entity.TicketMessage;
import cn.xuetu.support.mapper.FavoriteMapper;
import cn.xuetu.support.mapper.TicketMapper;
import cn.xuetu.support.mapper.TicketMessageMapper;
import cn.xuetu.support.service.NotificationService;
import cn.xuetu.support.service.SupportService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupportServiceImpl implements SupportService {
    private final FavoriteMapper favorites;
    private final TicketMapper tickets;
    private final TicketMessageMapper messages;
    private final CatalogService catalog;
    private final StudentMapper students;
    private final EnrollmentService orders;
    private final NotificationService notifications;

    public SupportServiceImpl(
            FavoriteMapper favorites,
            TicketMapper tickets,
            TicketMessageMapper messages,
            CatalogService catalog,
            StudentMapper students,
            EnrollmentService orders,
            NotificationService notifications) {
        this.favorites = favorites;
        this.tickets = tickets;
        this.messages = messages;
        this.catalog = catalog;
        this.students = students;
        this.orders = orders;
        this.notifications = notifications;
    }

    @Override
    public List<FavoriteView> favorites(long student) {
        return favorites
                .selectList(
                        new QueryWrapper<Favorite>()
                                .eq("student_id", student)
                                .orderByDesc("created_at"))
                .stream()
                .map(f -> new FavoriteView(f.id, catalog.course(f.courseId), f.createdAt))
                .toList();
    }

    @Transactional
    @Override
    public List<FavoriteView> favorite(long student, long courseId) {
        students.lock(student);
        catalog.course(courseId);
        if (favorites.selectCount(
                        new QueryWrapper<Favorite>()
                                .eq("student_id", student)
                                .eq("course_id", courseId))
                == 0) {
            Favorite f = new Favorite();
            f.studentId = student;
            f.courseId = courseId;
            f.createdAt = LocalDateTime.now();
            favorites.insert(f);
        }
        return favorites(student);
    }

    @Transactional
    @Override
    public List<FavoriteView> unfavorite(long student, long course) {
        students.lock(student);
        favorites.delete(
                new QueryWrapper<Favorite>().eq("student_id", student).eq("course_id", course));
        return favorites(student);
    }

    @Override
    public List<TicketView> myTickets(long student) {
        return tickets
                .selectList(
                        new QueryWrapper<Ticket>()
                                .eq("student_id", student)
                                .orderByDesc("updated_at", "id"))
                .stream()
                .map(this::view)
                .toList();
    }

    @Override
    public List<TicketView> adminTickets(String status) {
        var q = new QueryWrapper<Ticket>();
        if (status != null && !status.isBlank()) {
            q.eq("status", status);
        }
        return tickets.selectList(q.orderByDesc("updated_at", "id")).stream()
                .map(this::view)
                .toList();
    }

    private TicketView view(Ticket t) {
        var m =
                messages
                        .selectList(
                                new QueryWrapper<TicketMessage>()
                                        .eq("ticket_id", t.id)
                                        .orderByAsc("created_at", "id"))
                        .stream()
                        .map(
                                x ->
                                        new TicketMessageView(
                                                x.id,
                                                students.selectById(x.senderId).displayName,
                                                x.senderRole,
                                                x.content,
                                                x.createdAt))
                        .toList();
        return new TicketView(
                t.id,
                t.studentId,
                students.selectById(t.studentId).displayName,
                t.title,
                t.category,
                t.priority,
                t.status,
                t.orderId,
                t.assignedTo == null ? null : students.selectById(t.assignedTo).displayName,
                t.createdAt,
                t.updatedAt,
                m);
    }

    @Transactional
    @Override
    public TicketView createTicket(
            long student, String title, String category, String content, Long orderId) {
        students.lock(student);
        if (orderId != null) {
            orders.detail(student, orderId);
        }
        if (!List.of("课程咨询", "报名订单", "教学服务", "账户问题", "其他").contains(category)) {
            throw ApiException.bad("请选择咨询类别");
        }
        Ticket t = new Ticket();
        t.studentId = student;
        t.title = title.strip();
        t.category = category;
        t.priority = "NORMAL";
        t.status = "OPEN";
        t.orderId = orderId;
        t.createdAt = LocalDateTime.now();
        t.updatedAt = t.createdAt;
        tickets.insert(t);
        append(t.id, student, "STUDENT", content);
        notifications.publish(student, "TICKET", "咨询工单已提交", t.title + " · 教务将在工单中回复。", "/support");
        return view(t);
    }

    private void append(long ticket, long sender, String role, String content) {
        TicketMessage m = new TicketMessage();
        m.ticketId = ticket;
        m.senderId = sender;
        m.senderRole = role;
        m.content = content.strip();
        m.createdAt = LocalDateTime.now();
        messages.insert(m);
    }

    @Transactional
    @Override
    public TicketView reply(long student, long id, String content) {
        Ticket t = tickets.lock(id);
        if (t == null || t.studentId != student) {
            throw ApiException.missing("咨询工单不存在");
        }
        if (t.status.equals("RESOLVED")) {
            t.status = "OPEN";
        }
        append(id, student, "STUDENT", content);
        t.updatedAt = LocalDateTime.now();
        tickets.updateById(t);
        return view(t);
    }

    @Transactional
    @Override
    public TicketView adminReply(
            long admin, long id, String content, String nextStatus, String priority) {
        Ticket t = tickets.lock(id);
        if (t == null) {
            throw ApiException.missing("咨询工单不存在");
        }
        if (!List.of("OPEN", "IN_PROGRESS", "RESOLVED").contains(nextStatus)) {
            throw ApiException.bad("工单状态无效");
        }
        if (!List.of("NORMAL", "HIGH", "URGENT").contains(priority)) {
            throw ApiException.bad("工单优先级无效");
        }
        t.status = nextStatus;
        t.priority = priority;
        t.assignedTo = admin;
        t.updatedAt = LocalDateTime.now();
        tickets.updateById(t);
        if (content != null && !content.isBlank()) {
            append(id, admin, "ADMIN", content);
        }
        notifications.publish(
                t.studentId,
                "TICKET",
                nextStatus.equals("RESOLVED") ? "咨询工单已解决" : "咨询工单有新进展",
                t.title
                        + (content == null || content.isBlank()
                                ? " · " + nextStatus
                                : " · " + content.substring(0, Math.min(120, content.length()))),
                "/support");
        return view(t);
    }
}
