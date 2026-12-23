package cn.xuetu.analytics.controller;

import cn.xuetu.analytics.dto.OperationsReport;
import cn.xuetu.analytics.service.OperationsAnalyticsService;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/analytics")
public class OperationsAnalyticsController {
    private final OperationsAnalyticsService service;

    public OperationsAnalyticsController(OperationsAnalyticsService service) {
        this.service = service;
    }

    @GetMapping
    public OperationsReport report(
            @RequestAttribute("studentId") long account,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return service.report(account, from, to);
    }
}
