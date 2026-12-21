package cn.xuetu.assistant.service;

import cn.xuetu.assistant.dto.AiMetrics;
import cn.xuetu.assistant.dto.ChatReply;
import cn.xuetu.assistant.dto.ChatTurn;
import cn.xuetu.assistant.dto.ConversationDetail;
import cn.xuetu.assistant.dto.ConversationSummary;
import java.util.List;

/** Business service contract. */
public interface ConversationService {
    List<ConversationSummary> list(long student);

    ConversationSummary create(long student, String title);

    ConversationDetail detail(long student, long id);

    void delete(long student, long id);

    ConversationSummary rename(long student, long id, String title);

    ChatReply chat(
            long student, Long conversationId, String question, List<ChatTurn> legacyHistory);

    void recordConfirmation(long student, Long id, String content);

    AiMetrics metrics();
}
