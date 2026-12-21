package cn.xuetu.storage.service.impl;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.storage.dto.FileDownload;
import cn.xuetu.storage.dto.StoredFileView;
import cn.xuetu.storage.entity.StoredFile;
import cn.xuetu.storage.infrastructure.MinioObjectStore;
import cn.xuetu.storage.mapper.StoredFileMapper;
import cn.xuetu.storage.service.ObjectStorageService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ObjectStorageServiceImpl implements ObjectStorageService {
    private static final Logger log = LoggerFactory.getLogger(ObjectStorageServiceImpl.class);
    private static final long MAX_BYTES = 8L * 1024 * 1024;
    private final StoredFileMapper files;
    private final MinioObjectStore objects;

    public ObjectStorageServiceImpl(StoredFileMapper files, MinioObjectStore objects) {
        this.files = files;
        this.objects = objects;
    }

    @Override
    public StoredFileView archive(long ownerId, String purpose, MultipartFile file) {
        if (!List.of(RESOURCE, KNOWLEDGE_IMPORT).contains(purpose)) {
            throw ApiException.bad("文件用途不支持");
        }
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw ApiException.bad("请选择不超过 8 MB 的文件");
        }
        String name = cleanName(file.getOriginalFilename());
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw ApiException.bad("读取上传文件失败");
        }
        if (content.length == 0 || content.length > MAX_BYTES) {
            throw ApiException.bad("请选择不超过 8 MB 的文件");
        }
        StoredFile row = new StoredFile();
        row.ownerId = ownerId;
        row.purpose = purpose;
        row.originalName = name;
        String type = file.getContentType();
        row.contentType =
                type == null || type.isBlank() || type.length() > 120
                        ? "application/octet-stream"
                        : type;
        row.objectKey =
                purpose.toLowerCase(java.util.Locale.ROOT)
                        + "/"
                        + ownerId
                        + "/"
                        + UUID.randomUUID();
        row.sizeBytes = (long) content.length;
        row.sha256 = sha256(content);
        row.state = "AVAILABLE";
        row.createdAt = LocalDateTime.now();
        objects.put(row.objectKey, content, row.contentType);
        try {
            files.insert(row);
        } catch (RuntimeException exception) {
            try {
                objects.remove(row.objectKey);
            } catch (RuntimeException cleanup) {
                log.warn("Unable to compensate failed object metadata insertion");
            }
            throw exception;
        }
        return view(row, ownerId);
    }

    @Override
    public PageResult<StoredFileView> files(
            long ownerId, String keyword, String purpose, PageQuery page) {
        var filter = new QueryWrapper<StoredFile>().eq("state", "AVAILABLE");
        if (ownerId == 0) {
            filter.eq("owner_id", 0);
        } else {
            filter.and(
                    q ->
                            q.eq("owner_id", ownerId)
                                    .or(w -> w.eq("owner_id", 0).eq("purpose", RESOURCE)));
        }
        if (keyword != null && !keyword.isBlank()) {
            filter.like("original_name", keyword.strip());
        }
        if (purpose != null && !purpose.isBlank()) {
            filter.eq("purpose", purpose);
        }
        long count = files.selectCount(filter);
        if (page.offset() >= count) {
            return PageResult.of(List.of(), count, page);
        }
        var rows =
                files.selectList(
                        filter.orderByDesc("created_at", "id")
                                .last("LIMIT " + page.size() + " OFFSET " + page.offset()));
        return PageResult.of(rows.stream().map(row -> view(row, ownerId)).toList(), count, page);
    }

    @Override
    public FileDownload download(long ownerId, long fileId) {
        var row = files.selectById(fileId);
        if (row == null
                || !"AVAILABLE".equals(row.state)
                || (row.ownerId != ownerId
                        && !(row.ownerId == 0 && RESOURCE.equals(row.purpose)))) {
            throw ApiException.missing("文件不存在");
        }
        byte[] content = objects.get(row.objectKey, row.sizeBytes);
        if (content.length != row.sizeBytes || !row.sha256.equals(sha256(content))) {
            throw ApiException.conflict("文件完整性校验失败");
        }
        return new FileDownload(row.originalName, content);
    }

    @Override
    public void deleteResource(long ownerId, long fileId) {
        var row = files.selectById(fileId);
        if (row == null || row.ownerId != ownerId || !"AVAILABLE".equals(row.state)) {
            throw ApiException.missing("文件不存在");
        }
        if (!RESOURCE.equals(row.purpose)) {
            throw ApiException.conflict("知识导入原件需要保留，不可从资料库删除");
        }
        markDeleting(row);
    }

    @Override
    public void discardImport(long ownerId, long fileId) {
        var row = files.selectById(fileId);
        if (row != null && row.ownerId == ownerId && KNOWLEDGE_IMPORT.equals(row.purpose)) {
            markDeleting(row);
        }
    }

    private void markDeleting(StoredFile row) {
        files.update(
                null,
                new UpdateWrapper<StoredFile>()
                        .eq("id", row.id)
                        .eq("state", "AVAILABLE")
                        .set("state", "DELETING"));
        cleanup(row);
    }

    private boolean cleanup(StoredFile row) {
        try {
            objects.remove(row.objectKey);
            files.delete(new QueryWrapper<StoredFile>().eq("id", row.id).eq("state", "DELETING"));
            return true;
        } catch (RuntimeException exception) {
            log.warn("Object cleanup deferred for file {}", row.id);
            return false;
        }
    }

    @Scheduled(initialDelay = 30000, fixedDelay = 30000)
    public void cleanDeletedObjects() {
        for (StoredFile row :
                files.selectList(
                        new QueryWrapper<StoredFile>()
                                .eq("state", "DELETING")
                                .orderByAsc("id")
                                .last("LIMIT 20"))) {
            if (!cleanup(row)) {
                break;
            }
        }
    }

    @Override
    public Map<String, Object> status() {
        return Map.of(
                "ready",
                objects.healthy(),
                "bucket",
                objects.bucket(),
                "files",
                files.selectCount(new QueryWrapper<StoredFile>().eq("state", "AVAILABLE")),
                "pendingDeletes",
                files.selectCount(new QueryWrapper<StoredFile>().eq("state", "DELETING")));
    }

    private StoredFileView view(StoredFile row, long owner) {
        return new StoredFileView(
                row.id,
                row.originalName,
                row.contentType,
                row.sizeBytes,
                row.sha256,
                row.purpose,
                row.ownerId == 0,
                row.ownerId == owner && RESOURCE.equals(row.purpose),
                row.createdAt);
    }

    private String cleanName(String original) {
        String name = original == null ? "file" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").strip();
        if (name.isBlank() || name.length() > 180 || ".".equals(name) || "..".equals(name)) {
            throw ApiException.bad("文件名称无效");
        }
        return name;
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
