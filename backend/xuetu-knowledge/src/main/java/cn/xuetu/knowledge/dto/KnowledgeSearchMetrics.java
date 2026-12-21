package cn.xuetu.knowledge.dto;

public record KnowledgeSearchMetrics(
        long requests, long success, long totalHits, long averageMs, String embeddingMode) {}
