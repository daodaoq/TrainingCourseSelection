package cn.xuetu.portal.application.impl;

import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.learning.service.LearningService;
import cn.xuetu.portal.application.DashboardFacade;
import cn.xuetu.portal.dto.StudentDashboard;
import cn.xuetu.support.service.NotificationService;
import cn.xuetu.support.service.SupportService;
import org.springframework.stereotype.Component;

@Component
public class DashboardFacadeImpl implements DashboardFacade {
    private final CatalogService catalog;
    private final EnrollmentService enrollment;
    private final LearningService learning;
    private final NotificationService notifications;
    private final SupportService support;

    public DashboardFacadeImpl(
            CatalogService catalog,
            EnrollmentService enrollment,
            LearningService learning,
            NotificationService notifications,
            SupportService support) {
        this.catalog = catalog;
        this.enrollment = enrollment;
        this.learning = learning;
        this.notifications = notifications;
        this.support = support;
    }

    @Override
    public StudentDashboard overview(long studentId) {
        var orders = enrollment.list(studentId, null);
        var records = learning.list(studentId);
        var courses = catalog.search(null, null, null);
        var upcoming = catalog.plans(null, null, "OPEN", null);
        return new StudentDashboard(
                courses.size(),
                upcoming.size(),
                orders.stream().filter(o -> "PENDING".equals(o.status())).count(),
                records.stream().filter(l -> "ACTIVE".equals(l.status())).count(),
                notifications.unread(studentId),
                support.favorites(studentId).size(),
                courses.stream().limit(4).toList(),
                upcoming.stream().limit(5).toList(),
                records.stream().filter(l -> !"CLOSED".equals(l.status())).limit(3).toList(),
                notifications.list(studentId, false).stream().limit(4).toList());
    }
}
