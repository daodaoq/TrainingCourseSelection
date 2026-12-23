package cn.xuetu.resource.dto;

import java.time.LocalDateTime;

public record ResourceView(
        long id,
        long courseId,
        String courseTitle,
        Long classId,
        String className,
        Long lessonId,
        String lessonTitle,
        String title,
        String description,
        String category,
        String fileName,
        String mediaType,
        long sizeBytes,
        String state,
        boolean previewable,
        boolean manageable,
        boolean accessed,
        long readers,
        LocalDateTime createdAt,
        LocalDateTime publishedAt) {}
