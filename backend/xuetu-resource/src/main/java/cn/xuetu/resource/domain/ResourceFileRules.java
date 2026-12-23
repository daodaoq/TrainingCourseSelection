package cn.xuetu.resource.domain;

import cn.xuetu.common.exception.ApiException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.web.multipart.MultipartFile;

public final class ResourceFileRules {
    public static final long MAX_BYTES = 32L * 1024 * 1024;

    private ResourceFileRules() {}

    public static byte[] content(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw ApiException.bad("请选择不超过 32 MB 的课程资源");
        }
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length == 0 || bytes.length > MAX_BYTES) {
                throw ApiException.bad("请选择不超过 32 MB 的课程资源");
            }
            return bytes;
        } catch (IOException exception) {
            throw ApiException.bad("读取文件失败");
        }
    }

    public static String name(String original) {
        String name = original == null ? "file" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").strip();
        if (name.isBlank() || name.length() > 180 || name.equals(".") || name.equals("..")) {
            throw ApiException.bad("文件名称无效");
        }
        return name;
    }

    public static String mediaType(String name, byte[] data) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf") && ascii(data, 0, "%PDF-")) {
            return "application/pdf";
        }
        if (lower.endsWith(".png")
                && data.length >= 8
                && (data[0] & 255) == 137
                && ascii(data, 1, "PNG")) {
            return "image/png";
        }
        if ((lower.endsWith(".jpg") || lower.endsWith(".jpeg"))
                && data.length >= 3
                && (data[0] & 255) == 255
                && (data[1] & 255) == 216
                && (data[2] & 255) == 255) {
            return "image/jpeg";
        }
        if (lower.endsWith(".mp4") && ascii(data, 4, "ftyp")) {
            return "video/mp4";
        }
        return "application/octet-stream";
    }

    private static boolean ascii(byte[] data, int start, String expected) {
        return data.length >= start + expected.length()
                && expected.equals(
                        new String(data, start, expected.length(), StandardCharsets.US_ASCII));
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public static boolean previewable(String media) {
        return media.equals("application/pdf")
                || media.equals("image/png")
                || media.equals("image/jpeg")
                || media.equals("video/mp4");
    }
}
