package cn.xuetu.attachment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cn.xuetu.common.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class AttachmentFilesTest {
    @Test
    void normalizesUntrustedFileNamesAndComputesDigest() {
        var bytes = "abc".getBytes(StandardCharsets.UTF_8);
        var file = new MockMultipartFile("files", "C:\\fakepath\\报告.txt", "text/plain", bytes);
        var result = AttachmentFiles.prepare(List.of(file)).get(0);
        assertEquals("报告.txt", result.name());
        assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                result.sha256());
    }

    @Test
    void rejectsEmptyOversizedAndExcessFiles() {
        var empty = new MockMultipartFile("files", "empty.txt", "text/plain", new byte[0]);
        var large =
                new MockMultipartFile(
                        "files",
                        "large.bin",
                        "application/octet-stream",
                        new byte[(int) AttachmentFiles.MAX_BYTES + 1]);
        var small = new MockMultipartFile("files", "small.txt", "text/plain", new byte[] {1});
        assertThrows(ApiException.class, () -> AttachmentFiles.prepare(List.of(empty)));
        assertThrows(ApiException.class, () -> AttachmentFiles.prepare(List.of(large)));
        assertThrows(
                ApiException.class,
                () -> AttachmentFiles.prepare(List.of(small, small, small, small)));
    }
}
