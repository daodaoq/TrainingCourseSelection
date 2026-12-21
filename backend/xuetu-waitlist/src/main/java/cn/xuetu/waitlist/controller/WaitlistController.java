package cn.xuetu.waitlist.controller;

import cn.xuetu.enrollment.dto.OrderView;
import cn.xuetu.waitlist.dto.WaitlistView;
import cn.xuetu.waitlist.service.WaitlistService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WaitlistController {
    private final WaitlistService service;

    public WaitlistController(WaitlistService service) {
        this.service = service;
    }

    @GetMapping("/api/waitlist")
    public List<WaitlistView> list(@RequestAttribute("studentId") long student) {
        return service.list(student);
    }

    @PostMapping("/api/waitlist/classes/{id}")
    public WaitlistView join(@RequestAttribute("studentId") long student, @PathVariable long id) {
        return service.join(student, id);
    }

    @PostMapping("/api/waitlist/{id}/cancel")
    public WaitlistView cancel(@RequestAttribute("studentId") long student, @PathVariable long id) {
        return service.cancel(student, id);
    }

    @PostMapping("/api/waitlist/{id}/claim")
    public OrderView claim(@RequestAttribute("studentId") long student, @PathVariable long id) {
        return service.claim(student, id);
    }

    @GetMapping("/api/admin/waitlist")
    public List<WaitlistView> all(@RequestParam(required = false) String status) {
        return service.all(status);
    }
}
