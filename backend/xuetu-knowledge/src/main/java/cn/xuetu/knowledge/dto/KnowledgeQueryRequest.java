package cn.xuetu.knowledge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KnowledgeQueryRequest(
        @NotBlank @Size(max = 1000) String query, @Min(1) @Max(8) Integer limit) {}
