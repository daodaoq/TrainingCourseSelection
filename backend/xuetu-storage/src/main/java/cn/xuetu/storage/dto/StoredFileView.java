package cn.xuetu.storage.dto;

import java.time.LocalDateTime;

public record StoredFileView(
        Long id,
        String name,
        String contentType,
        long sizeBytes,
        String sha256,
        String purpose,
        boolean official,
        boolean deletable,
        LocalDateTime createdAt) {}
