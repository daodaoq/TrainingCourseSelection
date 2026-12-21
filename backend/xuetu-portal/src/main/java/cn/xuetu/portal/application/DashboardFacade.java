package cn.xuetu.portal.application;

import cn.xuetu.portal.dto.StudentDashboard;

public interface DashboardFacade {
    StudentDashboard overview(long studentId);
}
