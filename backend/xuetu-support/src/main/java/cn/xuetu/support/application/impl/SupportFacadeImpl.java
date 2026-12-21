package cn.xuetu.support.application.impl;

import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.support.application.SupportFacade;
import cn.xuetu.support.dto.SupportOverview;
import cn.xuetu.support.service.NotificationService;
import cn.xuetu.support.service.SupportService;
import org.springframework.stereotype.Component;

@Component
public class SupportFacadeImpl implements SupportFacade {
    private final SupportService support;
    private final NotificationService notifications;
    private final EnrollmentService orders;

    public SupportFacadeImpl(
            SupportService support, NotificationService notifications, EnrollmentService orders) {
        this.support = support;
        this.notifications = notifications;
        this.orders = orders;
    }

    @Override
    public SupportOverview overview(long studentId) {
        var tickets = support.myTickets(studentId);
        long active = tickets.stream().filter(t -> !"RESOLVED".equals(t.status())).count();
        return new SupportOverview(
                support.favorites(studentId),
                tickets,
                notifications.list(studentId, false),
                orders.list(studentId, null),
                active,
                notifications.unread(studentId));
    }
}
