package cn.xuetu.search.dto;

import java.util.Map;

public record SearchHit(Map<String, Object> source, double score) {}
