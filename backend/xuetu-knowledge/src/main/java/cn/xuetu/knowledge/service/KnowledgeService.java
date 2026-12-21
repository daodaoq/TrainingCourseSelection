package cn.xuetu.knowledge.service;

import cn.xuetu.knowledge.dto.KnowledgeChunkView;
import cn.xuetu.knowledge.dto.KnowledgeDocumentView;
import cn.xuetu.knowledge.dto.KnowledgeSearch;
import cn.xuetu.knowledge.dto.KnowledgeStatus;
import java.util.List;

/** Business service contract. */
public interface KnowledgeService {
    List<KnowledgeDocumentView> docs(long owner);

    KnowledgeStatus status(long owner);

    KnowledgeDocumentView add(long owner, String title, String source, String body);

    void delete(long owner, long id);

    KnowledgeSearch search(long owner, String query, int limit);

    java.util.List<KnowledgeChunkView> chunks(long owner, long documentId);

    KnowledgeDocumentView reindex(long owner, long documentId);
}
