package cn.xuetu.knowledge.service;

import cn.xuetu.knowledge.dto.KnowledgeSearchMetrics;

/** Business service contract. */
public interface SearchAudit {
    void record(long student, String query, String mode, int hits, long ms, boolean success);

    KnowledgeSearchMetrics summary();
}
