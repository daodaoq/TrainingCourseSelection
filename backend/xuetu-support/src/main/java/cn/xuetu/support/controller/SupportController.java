package cn.xuetu.support.controller;

import cn.xuetu.support.application.SupportFacade;
import cn.xuetu.support.dto.FavoriteView;
import cn.xuetu.support.dto.SupportOverview;
import cn.xuetu.support.dto.TicketCreateRequest;
import cn.xuetu.support.dto.TicketReplyRequest;
import cn.xuetu.support.dto.TicketView;
import cn.xuetu.support.entity.Notification;
import cn.xuetu.support.service.NotificationService;
import cn.xuetu.support.service.SupportService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/support")
public class SupportController {
    private final SupportService service;
    private final NotificationService notifications;
    private final SupportFacade facade;

    public SupportController(
            SupportService service, NotificationService notifications, SupportFacade facade) {
        this.service = service;
        this.notifications = notifications;
        this.facade = facade;
    }

    @GetMapping("/overview")
    public SupportOverview overview(@RequestAttribute("studentId") long student) {
        return facade.overview(student);
    }

    @GetMapping("/favorites")
    public List<FavoriteView> favorites(@RequestAttribute("studentId") long student) {
        return service.favorites(student);
    }

    @PostMapping("/favorites/{courseId}")
    public List<FavoriteView> favorite(
            @RequestAttribute("studentId") long student, @PathVariable long courseId) {
        return service.favorite(student, courseId);
    }

    @DeleteMapping("/favorites/{courseId}")
    public List<FavoriteView> removeFavorite(
            @RequestAttribute("studentId") long student, @PathVariable long courseId) {
        return service.unfavorite(student, courseId);
    }

    @GetMapping("/tickets")
    public List<TicketView> tickets(@RequestAttribute("studentId") long student) {
        return service.myTickets(student);
    }

    @PostMapping("/tickets")
    public TicketView create(
            @RequestAttribute("studentId") long student,
            @Valid @RequestBody TicketCreateRequest r) {
        return service.createTicket(student, r.title(), r.category(), r.content(), r.orderId());
    }

    @PostMapping("/tickets/{id}/reply")
    public TicketView reply(
            @RequestAttribute("studentId") long student,
            @PathVariable long id,
            @Valid @RequestBody TicketReplyRequest r) {
        return service.reply(student, id, r.content());
    }

    @GetMapping("/notifications")
    public List<Notification> notifications(
            @RequestAttribute("studentId") long student,
            @RequestParam(defaultValue = "false") boolean unread) {
        return notifications.list(student, unread);
    }

    @GetMapping("/notifications/unread")
    public Map<String, Long> count(@RequestAttribute("studentId") long student) {
        return Map.of("count", notifications.unread(student));
    }

    @PostMapping("/notifications/{id}/read")
    public Map<String, Boolean> read(
            @RequestAttribute("studentId") long student, @PathVariable long id) {
        notifications.read(student, id);
        return Map.of("success", true);
    }

    @PostMapping("/notifications/read-all")
    public Map<String, Boolean> readAll(@RequestAttribute("studentId") long student) {
        notifications.readAll(student);
        return Map.of("success", true);
    }
}
