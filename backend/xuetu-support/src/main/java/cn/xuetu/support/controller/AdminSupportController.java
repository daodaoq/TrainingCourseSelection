package cn.xuetu.support.controller;

import cn.xuetu.support.dto.TicketAdminUpdateRequest;
import cn.xuetu.support.dto.TicketView;
import cn.xuetu.support.service.SupportService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/support")
public class AdminSupportController {
    private final SupportService service;

    public AdminSupportController(SupportService service) {
        this.service = service;
    }

    @GetMapping("/tickets")
    public List<TicketView> list(@RequestParam(required = false) String status) {
        return service.adminTickets(status);
    }

    @PostMapping("/tickets/{id}/reply")
    public TicketView reply(
            @RequestAttribute("studentId") long admin,
            @PathVariable long id,
            @Valid @RequestBody TicketAdminUpdateRequest r) {
        return service.adminReply(admin, id, r.content(), r.status(), r.priority());
    }
}
