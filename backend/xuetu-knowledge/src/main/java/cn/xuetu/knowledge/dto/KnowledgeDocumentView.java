package cn.xuetu.knowledge.dto;

import java.time.LocalDateTime;

public record KnowledgeDocumentView(
        Long id,
        String title,
        String source,
        String body,
        boolean official,
        int chunks,
        LocalDateTime createdAt) {}
