package cn.xuetu.search.dto;

import java.util.List;

public record SearchResponse(long total, List<SearchHit> hits) {}
