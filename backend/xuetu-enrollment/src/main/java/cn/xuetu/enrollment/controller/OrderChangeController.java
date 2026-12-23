package cn.xuetu.enrollment.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.enrollment.dto.OrderChangeReview;
import cn.xuetu.enrollment.entity.OrderChangeRequest;
import cn.xuetu.enrollment.service.OrderChangeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderChangeController {
    private final OrderChangeService service;

    public OrderChangeController(OrderChangeService service) {
        this.service = service;
    }

    @GetMapping("/api/orders/changes")
    public List<OrderChangeRequest> mine(@RequestAttribute("studentId") long account) {
        return service.mine(account);
    }

    @PostMapping("/api/orders/changes/{id}/withdraw")
    public OrderChangeRequest withdraw(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        return service.withdraw(account, id);
    }

    @GetMapping("/api/admin/order-changes")
    public PageResult<OrderChangeRequest> queue(
            @RequestAttribute("studentId") long account,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.queue(account, status, new PageQuery(page, size));
    }

    @PostMapping("/api/admin/order-changes/{id}/review")
    public OrderChangeRequest review(
            @RequestAttribute("studentId") long account,
            @PathVariable long id,
            @Valid @RequestBody OrderChangeReview request) {
        return service.review(account, id, request.decision(), request.note());
    }
}
