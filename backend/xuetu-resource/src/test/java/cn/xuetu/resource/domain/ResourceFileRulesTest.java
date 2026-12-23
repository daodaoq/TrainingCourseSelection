package cn.xuetu.resource.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ResourceFileRulesTest {
    @Test
    void previewTypeMustMatchFileSignature() {
        assertEquals(
                "application/pdf",
                ResourceFileRules.mediaType(
                        "lesson.pdf", "%PDF-1.4".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(
                "application/octet-stream",
                ResourceFileRules.mediaType(
                        "lesson.pdf",
                        "<script>alert(1)</script>".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(
                "application/octet-stream",
                ResourceFileRules.mediaType(
                        "unsafe.svg", "<svg/>".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void stripsPathFromFileName() {
        assertEquals("lecture.pdf", ResourceFileRules.name("C:\\temp\\lecture.pdf"));
        assertEquals("lecture.pdf", ResourceFileRules.name("../lecture.pdf"));
    }
}
