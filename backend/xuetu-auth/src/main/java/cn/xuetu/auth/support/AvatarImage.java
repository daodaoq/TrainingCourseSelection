package cn.xuetu.auth.support;

import cn.xuetu.common.exception.ApiException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.web.multipart.MultipartFile;

public final class AvatarImage {
    private static final int MAX_UPLOAD_BYTES = 2 * 1024 * 1024;
    private static final int MAX_SIDE = 4096;
    private static final int SIZE = 256;
    public static final int MAX_NORMALIZED_BYTES = 512 * 1024;

    private AvatarImage() {}

    public static byte[] normalize(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_UPLOAD_BYTES) {
            throw ApiException.bad("请选择不超过 2 MB 的头像图片");
        }
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length == 0 || bytes.length > MAX_UPLOAD_BYTES) {
                throw ApiException.bad("请选择不超过 2 MB 的头像图片");
            }
            try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) {
                    throw ApiException.bad("仅支持 PNG 和 JPEG 图片");
                }
                ImageReader reader = readers.next();
                try {
                    String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    if (!format.equals("png") && !format.equals("jpeg")) {
                        throw ApiException.bad("仅支持 PNG 和 JPEG 图片");
                    }
                    reader.setInput(input, true, true);
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (width < 1 || height < 1 || width > MAX_SIDE || height > MAX_SIDE) {
                        throw ApiException.bad("头像图片宽高不能超过 4096 像素");
                    }
                    return squarePng(reader.read(0), width, height);
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | IllegalArgumentException exception) {
            throw ApiException.bad("头像图片无法读取");
        }
    }

    private static byte[] squarePng(BufferedImage source, int width, int height)
            throws IOException {
        int side = Math.min(width, height);
        int x = (width - side) / 2;
        int y = (height - side) / 2;
        BufferedImage target = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, SIZE, SIZE, x, y, x + side, y + side, null);
        } finally {
            graphics.dispose();
        }
        try (var output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(target, "png", output)) {
                throw new IOException("PNG writer unavailable");
            }
            return output.toByteArray();
        }
    }
}
