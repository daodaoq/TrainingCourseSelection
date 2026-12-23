package cn.xuetu.enrollment.controller;

import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.enrollment.application.OrderFacade;
import cn.xuetu.enrollment.dto.CheckoutPreview;
import cn.xuetu.enrollment.dto.EnrollmentClassRequest;
import cn.xuetu.enrollment.dto.EnrollmentEligibility;
import cn.xuetu.enrollment.dto.OrderCenterView;
import cn.xuetu.enrollment.dto.OrderChangeInput;
import cn.xuetu.enrollment.dto.OrderView;
import cn.xuetu.enrollment.entity.OrderChangeRequest;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.enrollment.service.OrderChangeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/orders")
public class EnrollmentController {
    private final EnrollmentService service;
    private final OrderFacade facade;
    private final OrderChangeService changes;

    public EnrollmentController(
            EnrollmentService service, OrderFacade facade, OrderChangeService changes) {
        this.service = service;
        this.facade = facade;
        this.changes = changes;
    }

    @GetMapping
    public List<OrderView> list(
            @RequestAttribute("studentId") long student,
            @RequestParam(required = false) String status) {
        return service.list(student, status);
    }

    @GetMapping("/center")
    public OrderCenterView center(
            @RequestAttribute("studentId") long student,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return facade.center(student, status, keyword, new PageQuery(page, size));
    }

    @GetMapping("/checkout/{classId}")
    public CheckoutPreview checkout(
            @RequestAttribute("studentId") long student,
            @PathVariable @Positive long classId,
            @RequestParam(required = false) Long couponId) {
        return facade.checkout(student, classId, couponId);
    }

    @GetMapping("/{id}")
    public OrderView detail(
            @RequestAttribute("studentId") long student, @PathVariable @Positive long id) {
        return service.detail(student, id);
    }

    @GetMapping("/eligibility/{classId}")
    public EnrollmentEligibility eligibility(
            @RequestAttribute("studentId") long student, @PathVariable @Positive long classId) {
        return service.eligibility(student, classId);
    }

    @PostMapping
    public ResponseEntity<OrderView> create(
            @RequestAttribute("studentId") long student,
            @Valid @RequestBody EnrollmentClassRequest request) {
        OrderView order = service.create(student, request.classId(), request.couponId());
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    @PostMapping("/{id}/pay")
    public OrderView pay(
            @RequestAttribute("studentId") long student, @PathVariable @Positive long id) {
        return service.pay(student, id);
    }

    @PostMapping("/{id}/cancel")
    public OrderView cancel(
            @RequestAttribute("studentId") long student, @PathVariable @Positive long id) {
        return service.cancel(student, id);
    }

    @GetMapping("/{id}/transfer-options")
    public List<ClassView> options(
            @RequestAttribute("studentId") long student, @PathVariable @Positive long id) {
        return service.transferOptions(student, id);
    }

    @PostMapping("/{id}/transfer")
    public OrderChangeRequest transfer(
            @RequestAttribute("studentId") long student,
            @PathVariable @Positive long id,
            @Valid @RequestBody OrderChangeInput request) {
        return changes.apply(student, id, "TRANSFER", request.classId(), request.reason());
    }

    @PostMapping("/{id}/refund")
    public OrderChangeRequest refund(
            @RequestAttribute("studentId") long student,
            @PathVariable @Positive long id,
            @Valid @RequestBody(required = false) OrderChangeInput request) {
        return changes.apply(
                student, id, "REFUND", null, request == null ? null : request.reason());
    }
}
