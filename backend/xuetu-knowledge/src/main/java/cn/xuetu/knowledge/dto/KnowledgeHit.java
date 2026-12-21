package cn.xuetu.knowledge.dto;

public record KnowledgeHit(
        long documentId, String title, String source, int chunk, double score, String text) {}
