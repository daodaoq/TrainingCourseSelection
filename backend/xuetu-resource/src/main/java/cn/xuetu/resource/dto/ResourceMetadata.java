package cn.xuetu.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResourceMetadata(
        @NotBlank @Size(max = 160) String title,
        @Size(max = 1000) String description,
        @NotBlank String category) {}
