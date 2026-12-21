package cn.xuetu.messaging.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.messaging.entity.OutboxEvent;
import cn.xuetu.messaging.service.EventOutbox;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/messaging")
public class MessagingAdminController {
    private final EventOutbox outbox;

    public MessagingAdminController(EventOutbox outbox) {
        this.outbox = outbox;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return outbox.status();
    }

    @GetMapping("/events")
    public PageResult<OutboxEvent> events(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String route,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return outbox.events(status, route, new PageQuery(page, size));
    }

    @PostMapping("/events/{id}/retry")
    public Map<String, Boolean> retry(@PathVariable long id) {
        outbox.retryDead(id);
        return Map.of("success", true);
    }
}
