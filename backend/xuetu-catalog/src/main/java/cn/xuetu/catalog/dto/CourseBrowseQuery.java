package cn.xuetu.catalog.dto;

import cn.xuetu.common.dto.PageQuery;
import jakarta.validation.constraints.Size;

public record CourseBrowseQuery(
        @Size(max = 100) String keyword,
        @Size(max = 50) String category,
        @Size(max = 30) String level,
        String sort,
        PageQuery pagination) {}
