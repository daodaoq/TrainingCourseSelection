package cn.xuetu.assistant.controller;

import cn.xuetu.assistant.dto.AiMetrics;
import cn.xuetu.assistant.service.ConversationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ai")
public class AdminAiController {
    private final ConversationService conversations;

    public AdminAiController(ConversationService conversations) {
        this.conversations = conversations;
    }

    @GetMapping("/metrics")
    public AiMetrics metrics() {
        return conversations.metrics();
    }
}
