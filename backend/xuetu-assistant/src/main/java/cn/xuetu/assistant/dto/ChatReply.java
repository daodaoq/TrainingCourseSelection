package cn.xuetu.assistant.dto;

import cn.xuetu.knowledge.dto.KnowledgeHit;
import java.util.List;

public record ChatReply(
        Long conversationId,
        String answer,
        String mode,
        List<KnowledgeHit> sources,
        List<ActionCard> actions,
        List<String> tools,
        List<ToolEvent> toolEvents) {}
