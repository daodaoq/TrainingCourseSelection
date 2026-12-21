package cn.xuetu.knowledge.service;

import cn.xuetu.knowledge.dto.KnowledgeHit;
import java.util.List;
import java.util.Optional;

/** Optional full-text retrieval channel used alongside the vector index. */
public interface KnowledgeLexicalSearch {
    Optional<List<KnowledgeHit>> find(long ownerId, String query, int limit);
}
