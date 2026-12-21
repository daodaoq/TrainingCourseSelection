package cn.xuetu.assistant.application;

import cn.xuetu.assistant.dto.ActionConfirmationRequest;
import cn.xuetu.assistant.dto.ActionConfirmationResult;
import cn.xuetu.assistant.dto.AssistantChatRequest;
import cn.xuetu.assistant.dto.AssistantWorkspace;
import cn.xuetu.assistant.dto.ChatReply;

public interface AssistantFacade {
    AssistantWorkspace workspace(long studentId);

    ChatReply chat(long studentId, AssistantChatRequest request);

    ActionConfirmationResult confirm(long studentId, ActionConfirmationRequest request);
}
