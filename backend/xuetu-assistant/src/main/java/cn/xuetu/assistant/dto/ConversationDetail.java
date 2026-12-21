package cn.xuetu.assistant.dto;

import java.util.List;

public record ConversationDetail(
        ConversationSummary conversation, List<ConversationMessage> messages) {}
