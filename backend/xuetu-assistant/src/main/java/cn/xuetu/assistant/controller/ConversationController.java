package cn.xuetu.assistant.controller;

import cn.xuetu.assistant.dto.ConversationDetail;
import cn.xuetu.assistant.dto.ConversationSummary;
import cn.xuetu.assistant.dto.ConversationTitleRequest;
import cn.xuetu.assistant.service.ConversationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({
    "/api/assistant/conversations",
    "/api/admin/assistant/conversations",
    "/api/teacher/assistant/conversations"
})
public class ConversationController {
    private final ConversationService conversations;

    public ConversationController(ConversationService conversations) {
        this.conversations = conversations;
    }

    @GetMapping
    public List<ConversationSummary> list(@RequestAttribute("studentId") long studentId) {
        return conversations.list(studentId);
    }

    @PostMapping
    public ResponseEntity<ConversationSummary> create(
            @RequestAttribute("studentId") long studentId,
            @Valid @RequestBody ConversationTitleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(conversations.create(studentId, request.title()));
    }

    @GetMapping("/{id}")
    public ConversationDetail detail(
            @RequestAttribute("studentId") long studentId, @PathVariable long id) {
        return conversations.detail(studentId, id);
    }

    @PutMapping("/{id}")
    public ConversationSummary rename(
            @RequestAttribute("studentId") long studentId,
            @PathVariable long id,
            @Valid @RequestBody ConversationTitleRequest request) {
        return conversations.rename(studentId, id, request.title());
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> delete(
            @RequestAttribute("studentId") long studentId, @PathVariable long id) {
        conversations.delete(studentId, id);
        return Map.of("success", true);
    }
}
