package cn.xuetu.knowledge.dto;

public record RetrievalTrace(
        boolean vectorAvailable,
        boolean keywordAvailable,
        int vectorCandidates,
        int keywordCandidates,
        int uniqueCandidates,
        String rerankMethod) {}
