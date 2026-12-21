package cn.xuetu.evaluation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ReviewModerationRequest(
        @NotBlank @Pattern(regexp = "APPROVE|REJECT|HIDE|RESTORE") String decision,
        @Size(max = 500) String note) {}
