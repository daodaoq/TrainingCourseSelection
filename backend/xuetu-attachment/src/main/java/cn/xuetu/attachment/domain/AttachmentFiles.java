package cn.xuetu.attachment.domain;

import cn.xuetu.common.exception.ApiException;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public final class AttachmentFiles {
    public static final int MAX_COUNT = 3;
    public static final long MAX_BYTES = 8L * 1024 * 1024;

    private AttachmentFiles() {}

    public record Prepared(String name, byte[] bytes, String sha256) {}

    public static List<Prepared> prepare(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        if (files.size() > MAX_COUNT) {
            throw ApiException.bad("每次最多上传 3 个附件");
        }
        List<Prepared> prepared = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
                throw ApiException.bad("单个附件必须大于 0 且不超过 8 MB");
            }
            String original = file.getOriginalFilename();
            String name = original == null ? "file" : original.replace('\\', '/');
            name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").strip();
            if (name.isBlank() || name.length() > 180 || name.equals(".") || name.equals("..")) {
                throw ApiException.bad("附件名称无效");
            }
            try {
                byte[] bytes = file.getBytes();
                if (bytes.length == 0 || bytes.length > MAX_BYTES) {
                    throw ApiException.bad("单个附件必须大于 0 且不超过 8 MB");
                }
                prepared.add(new Prepared(name, bytes, sha256(bytes)));
            } catch (IOException exception) {
                throw ApiException.bad("读取附件失败");
            }
        }
        return List.copyOf(prepared);
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
