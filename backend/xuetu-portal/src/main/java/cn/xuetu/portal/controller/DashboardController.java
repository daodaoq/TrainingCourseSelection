package cn.xuetu.portal.controller;

import cn.xuetu.portal.application.DashboardFacade;
import cn.xuetu.portal.dto.StudentDashboard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {
    private final DashboardFacade dashboard;

    public DashboardController(DashboardFacade dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/api/dashboard")
    public StudentDashboard dashboard(@RequestAttribute("studentId") long student) {
        return dashboard.overview(student);
    }
}
