package cn.xuetu.attachment.dto;

import java.util.List;

public record AssignmentAttachments(
        List<AttachmentView> materials, List<AttachmentView> submission) {}
