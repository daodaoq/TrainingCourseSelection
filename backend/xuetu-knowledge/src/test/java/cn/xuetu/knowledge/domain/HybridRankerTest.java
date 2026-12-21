package cn.xuetu.knowledge.domain;

import static org.junit.jupiter.api.Assertions.*;

import cn.xuetu.knowledge.dto.KnowledgeHit;
import java.util.List;
import org.junit.jupiter.api.Test;

class HybridRankerTest {
    @Test
    void overlappingHitRisesAboveSingleChannelLeadersAndIsDeduplicated() {
        var vectorOnly = hit(1, 1);
        var keywordOnly = hit(2, 1);
        var shared = hit(3, 2);
        var result =
                HybridRanker.rank(List.of(vectorOnly, shared), List.of(keywordOnly, shared), 3);
        assertEquals(3, result.uniqueCandidates());
        assertEquals(3L, result.hits().get(0).documentId());
        assertEquals(2, result.hits().get(0).chunk());
        assertTrue(result.hits().get(0).score() > result.hits().get(1).score());
    }

    private KnowledgeHit hit(long id, int chunk) {
        return new KnowledgeHit(id, "Title", "Source", chunk, 0.9, "Content");
    }
}
