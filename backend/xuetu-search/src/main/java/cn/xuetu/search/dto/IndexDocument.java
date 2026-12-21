package cn.xuetu.search.dto;

import java.util.Map;

public record IndexDocument(String id, Map<String, Object> fields) {}
