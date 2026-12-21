package cn.xuetu.admin.controller;

import cn.xuetu.admin.application.AdminQueryFacade;
import cn.xuetu.admin.dto.AdminLearning;
import cn.xuetu.admin.dto.AdminOrder;
import cn.xuetu.admin.dto.StudentView;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminRecordsController {
    private final AdminQueryFacade queries;

    public AdminRecordsController(AdminQueryFacade queries) {
        this.queries = queries;
    }

    @GetMapping("/students/page")
    public PageResult<StudentView> studentPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queries.learners(keyword, new PageQuery(page, size));
    }

    @GetMapping("/orders/page")
    public PageResult<AdminOrder> orderPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queries.orders(keyword, status, new PageQuery(page, size));
    }

    @GetMapping("/learning/page")
    public PageResult<AdminLearning> learningPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queries.learning(keyword, status, new PageQuery(page, size));
    }
}
