package cn.xuetu.knowledge.dto;

import java.util.List;

public record KnowledgeSearch(String mode, List<KnowledgeHit> hits, RetrievalTrace retrieval) {}
