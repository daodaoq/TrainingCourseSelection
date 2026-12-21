package cn.xuetu.assistant.dto;

import java.util.List;

public record AssistantWorkspace(AssistantStatus status, List<ConversationSummary> conversations) {}
