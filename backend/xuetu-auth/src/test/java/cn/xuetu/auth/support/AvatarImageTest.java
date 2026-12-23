package cn.xuetu.auth.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.xuetu.common.exception.ApiException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class AvatarImageTest {
    @Test
    void normalizesUploadedImagesToSquarePng() throws IOException {
        BufferedImage source = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
        try (var bytes = new ByteArrayOutputStream()) {
            ImageIO.write(source, "jpeg", bytes);
            var file =
                    new MockMultipartFile(
                            "file", "portrait.jpg", "image/jpeg", bytes.toByteArray());
            byte[] normalized = AvatarImage.normalize(file);
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(normalized));
            assertEquals(256, image.getWidth());
            assertEquals(256, image.getHeight());
            assertTrue(normalized.length < AvatarImage.MAX_NORMALIZED_BYTES);
        }
    }

    @Test
    void rejectsNonImageContentEvenWhenClaimedToBePng() {
        var file = new MockMultipartFile("file", "fake.png", "image/png", new byte[] {1, 2, 3});
        assertThrows(ApiException.class, () -> AvatarImage.normalize(file));
    }

    @Test
    void rejectsFilesBeyondUploadLimit() {
        var file =
                new MockMultipartFile(
                        "file", "large.png", "image/png", new byte[2 * 1024 * 1024 + 1]);
        assertThrows(ApiException.class, () -> AvatarImage.normalize(file));
    }
}
