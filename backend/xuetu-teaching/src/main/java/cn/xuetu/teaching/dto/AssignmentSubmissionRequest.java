package cn.xuetu.teaching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssignmentSubmissionRequest(@NotBlank @Size(max = 20000) String content) {}
