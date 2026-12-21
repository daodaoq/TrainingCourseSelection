package cn.xuetu.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KnowledgeImportRequest(
        @NotBlank @Size(max = 160) String title,
        @Size(max = 200) String source,
        @NotBlank @Size(max = 20000) String body) {}
