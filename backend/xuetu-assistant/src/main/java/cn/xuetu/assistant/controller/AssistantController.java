package cn.xuetu.assistant.controller;

import cn.xuetu.assistant.application.AssistantFacade;
import cn.xuetu.assistant.dto.ActionConfirmationRequest;
import cn.xuetu.assistant.dto.ActionConfirmationResult;
import cn.xuetu.assistant.dto.AssistantChatRequest;
import cn.xuetu.assistant.dto.AssistantStatus;
import cn.xuetu.assistant.dto.AssistantToolView;
import cn.xuetu.assistant.dto.AssistantWorkspace;
import cn.xuetu.assistant.dto.ChatReply;
import cn.xuetu.assistant.service.AssistantService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/assistant", "/api/admin/assistant", "/api/teacher/assistant"})
public class AssistantController {
    private final AssistantService assistant;
    private final AssistantFacade facade;

    public AssistantController(AssistantService assistant, AssistantFacade facade) {
        this.assistant = assistant;
        this.facade = facade;
    }

    @GetMapping("/status")
    public AssistantStatus status(@RequestAttribute("studentId") long accountId) {
        return assistant.status(accountId);
    }

    @GetMapping("/tools")
    public List<AssistantToolView> tools(@RequestAttribute("studentId") long account) {
        return assistant.tools(account);
    }

    @GetMapping("/workspace")
    public AssistantWorkspace workspace(@RequestAttribute("studentId") long studentId) {
        return facade.workspace(studentId);
    }

    @PostMapping("/chat")
    public ChatReply chat(
            @RequestAttribute("studentId") long studentId,
            @Valid @RequestBody AssistantChatRequest request) {
        return facade.chat(studentId, request);
    }

    @PostMapping("/confirm")
    public ActionConfirmationResult confirm(
            @RequestAttribute("studentId") long studentId,
            @Valid @RequestBody ActionConfirmationRequest request) {
        return facade.confirm(studentId, request);
    }
}
