package cn.xuetu.knowledge.dto;

import java.time.LocalDateTime;

public record ImportJobView(
        Long id,
        String title,
        String source,
        String fileName,
        String fileType,
        int textLength,
        int pageCount,
        String status,
        int attempts,
        Long documentId,
        Long fileId,
        String errorMessage,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
