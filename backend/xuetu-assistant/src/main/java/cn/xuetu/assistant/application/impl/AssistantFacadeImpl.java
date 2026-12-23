package cn.xuetu.assistant.application.impl;

import cn.xuetu.assistant.application.AssistantFacade;
import cn.xuetu.assistant.dto.ActionConfirmationRequest;
import cn.xuetu.assistant.dto.ActionConfirmationResult;
import cn.xuetu.assistant.dto.AssistantChatRequest;
import cn.xuetu.assistant.dto.AssistantWorkspace;
import cn.xuetu.assistant.dto.ChatReply;
import cn.xuetu.assistant.service.ActionRegistry;
import cn.xuetu.assistant.service.AssistantService;
import cn.xuetu.assistant.service.ConversationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AssistantFacadeImpl implements AssistantFacade {
    private static final Logger logger = LoggerFactory.getLogger(AssistantFacadeImpl.class);
    private final AssistantService assistant;
    private final ConversationService conversations;
    private final ActionRegistry actions;

    public AssistantFacadeImpl(
            AssistantService assistant, ConversationService conversations, ActionRegistry actions) {
        this.assistant = assistant;
        this.conversations = conversations;
        this.actions = actions;
    }

    @Override
    public AssistantWorkspace workspace(long studentId) {
        return new AssistantWorkspace(assistant.status(studentId), conversations.list(studentId));
    }

    @Override
    public ChatReply chat(long studentId, AssistantChatRequest request) {
        return conversations.chat(
                studentId, request.conversationId(), request.message(), request.history());
    }

    @Override
    public ActionConfirmationResult confirm(long studentId, ActionConfirmationRequest request) {
        // Validate the conversation before consuming the Redis token.
        Long conversationId = request.conversationId();
        if (conversationId != null) {
            conversations.detail(studentId, conversationId);
        }

        Object result = actions.confirm(studentId, request.token());
        String outcome =
                result instanceof cn.xuetu.enrollment.entity.OrderChangeRequest
                        ? "申请已提交，等待教务审批"
                        : "操作已成功办理";
        boolean historyRecorded = false;
        if (conversationId != null) {
            try {
                conversations.recordConfirmation(
                        studentId, conversationId, "✅ " + outcome + "，你可以在相应业务页面查看结果。");
                historyRecorded = true;
            } catch (RuntimeException exception) {
                // The domain transaction has succeeded: a history write failure must not imply that
                // the user needs to repeat an enrollment, payment or other completed operation.
                logger.warn(
                        "Business action confirmed but conversation history could not be updated: conversationId={}",
                        conversationId);
            }
        }
        return new ActionConfirmationResult(outcome, result, historyRecorded);
    }
}
