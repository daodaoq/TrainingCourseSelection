package cn.xuetu.assistant.service;

import cn.xuetu.assistant.dto.AssistantReply;
import cn.xuetu.assistant.dto.AssistantStatus;
import cn.xuetu.assistant.dto.AssistantToolView;
import cn.xuetu.assistant.dto.ChatTurn;
import java.util.List;

/** Business service contract. */
public interface AssistantService {
    AssistantStatus status(long account);

    List<AssistantToolView> tools(long account);

    AssistantReply ask(long student, String question, List<ChatTurn> history);
}
