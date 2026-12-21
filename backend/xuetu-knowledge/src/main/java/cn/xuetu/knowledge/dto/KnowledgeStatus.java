package cn.xuetu.knowledge.dto;

public record KnowledgeStatus(
        String embedding, String collection, boolean ready, int documents, int chunks) {}
