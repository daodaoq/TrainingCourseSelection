package cn.xuetu.knowledge.infrastructure;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TextChunkerTest {
    @Test
    void chunksLongChineseTextWithOverlapAndKeepsValidUnicode() {
        String text = "职业培训知识说明。学员需要独立完成学习任务，确认后提交资料。".repeat(100) + "🎓结业证书";
        var chunks = TextChunker.split(text);
        assertTrue(chunks.size() > 1);
        assertTrue(chunks.stream().allMatch(part -> part.length() <= 420));
        assertTrue(chunks.get(chunks.size() - 1).endsWith("🎓结业证书"));
        assertTrue(
                chunks.stream()
                        .noneMatch(
                                part ->
                                        Character.isLowSurrogate(part.charAt(0))
                                                || Character.isHighSurrogate(
                                                        part.charAt(part.length() - 1))));
    }

    @Test
    void blankTextDoesNotProduceChunks() {
        assertTrue(TextChunker.split("  \n ").isEmpty());
    }
}
