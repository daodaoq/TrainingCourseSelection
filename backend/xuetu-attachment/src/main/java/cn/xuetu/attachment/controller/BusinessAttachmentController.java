package cn.xuetu.attachment.controller;

import cn.xuetu.attachment.dto.AssignmentAttachments;
import cn.xuetu.attachment.dto.AttachmentStatistics;
import cn.xuetu.attachment.dto.AttachmentView;
import cn.xuetu.attachment.service.BusinessAttachmentService;
import cn.xuetu.support.dto.TicketView;
import cn.xuetu.teaching.dto.AssignmentView;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping({"/api/attachments", "/api/teacher/attachments", "/api/admin/attachments"})
public class BusinessAttachmentController {
    private final BusinessAttachmentService attachments;

    public BusinessAttachmentController(BusinessAttachmentService attachments) {
        this.attachments = attachments;
    }

    @GetMapping("/assignments/{id}")
    public AssignmentAttachments assignment(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        return attachments.assignment(account, id);
    }

    @PostMapping("/assignments/{id}/materials")
    public List<AttachmentView> materials(
            @RequestAttribute("studentId") long account,
            @PathVariable long id,
            @RequestParam("files") List<MultipartFile> files) {
        return attachments.addMaterials(account, id, files);
    }

    @DeleteMapping("/assignments/{id}/materials/{fileId}")
    public Map<String, Boolean> removeMaterial(
            @RequestAttribute("studentId") long account,
            @PathVariable long id,
            @PathVariable long fileId) {
        attachments.removeMaterial(account, id, fileId);
        return Map.of("success", true);
    }

    @PostMapping("/assignments/{id}/submit")
    public AssignmentView submit(
            @RequestAttribute("studentId") long account,
            @PathVariable long id,
            @RequestParam(defaultValue = "") String content,
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        return attachments.submit(account, id, content, files);
    }

    @GetMapping("/submissions/{id}")
    public List<AttachmentView> submission(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        return attachments.submission(account, id);
    }

    @GetMapping("/tickets/{id}")
    public List<AttachmentView> ticket(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        return attachments.ticket(account, id);
    }

    @PostMapping("/tickets")
    public TicketView createTicket(
            @RequestAttribute("studentId") long account,
            @RequestParam String title,
            @RequestParam String category,
            @RequestParam(defaultValue = "") String content,
            @RequestParam(required = false) Long orderId,
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        return attachments.createTicket(account, title, category, content, orderId, files);
    }

    @PostMapping("/tickets/{id}/reply")
    public TicketView reply(
            @RequestAttribute("studentId") long account,
            @PathVariable long id,
            @RequestParam(defaultValue = "") String content,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        return attachments.reply(account, id, content, status, priority, files);
    }

    @GetMapping("/statistics")
    public AttachmentStatistics statistics(@RequestAttribute("studentId") long account) {
        return attachments.statistics(account);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        var file = attachments.download(account, id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(file.name(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(file.bytes());
    }
}
