package cn.xuetu.attachment.dto;

import cn.xuetu.attachment.entity.BusinessAttachment;
import java.time.LocalDateTime;

public record AttachmentView(
        Long id,
        String businessType,
        Long targetId,
        String name,
        long sizeBytes,
        LocalDateTime createdAt) {
    public static AttachmentView from(BusinessAttachment file) {
        return new AttachmentView(
                file.id,
                file.businessType,
                file.targetId,
                file.originalName,
                file.sizeBytes,
                file.createdAt);
    }
}
