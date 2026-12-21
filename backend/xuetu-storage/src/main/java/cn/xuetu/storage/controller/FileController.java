package cn.xuetu.storage.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.storage.dto.FileDownload;
import cn.xuetu.storage.dto.StoredFileView;
import cn.xuetu.storage.service.ObjectStorageService;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class FileController {
    private final ObjectStorageService storage;

    public FileController(ObjectStorageService storage) {
        this.storage = storage;
    }

    @GetMapping("/api/files/page")
    public PageResult<StoredFileView> personalFiles(
            @RequestAttribute("studentId") long student,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String purpose,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return storage.files(student, keyword, purpose, new PageQuery(page, size));
    }

    @PostMapping("/api/files")
    public ResponseEntity<StoredFileView> upload(
            @RequestAttribute("studentId") long student, @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(storage.archive(student, ObjectStorageService.RESOURCE, file));
    }

    @GetMapping("/api/files/{id}/download")
    public ResponseEntity<byte[]> download(
            @RequestAttribute("studentId") long student, @PathVariable long id) {
        return attachment(storage.download(student, id));
    }

    @DeleteMapping("/api/files/{id}")
    public Map<String, Boolean> delete(
            @RequestAttribute("studentId") long student, @PathVariable long id) {
        storage.deleteResource(student, id);
        return Map.of("success", true);
    }

    @GetMapping("/api/admin/files/page")
    public PageResult<StoredFileView> officialFiles(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String purpose,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return storage.files(0, keyword, purpose, new PageQuery(page, size));
    }

    @PostMapping("/api/admin/files")
    public ResponseEntity<StoredFileView> officialUpload(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(storage.archive(0, ObjectStorageService.RESOURCE, file));
    }

    @GetMapping("/api/admin/files/{id}/download")
    public ResponseEntity<byte[]> officialDownload(@PathVariable long id) {
        return attachment(storage.download(0, id));
    }

    @DeleteMapping("/api/admin/files/{id}")
    public Map<String, Boolean> officialDelete(@PathVariable long id) {
        storage.deleteResource(0, id);
        return Map.of("success", true);
    }

    @GetMapping("/api/admin/storage/status")
    public Map<String, Object> status() {
        return storage.status();
    }

    private ResponseEntity<byte[]> attachment(FileDownload file) {
        String disposition =
                ContentDisposition.attachment()
                        .filename(file.name(), StandardCharsets.UTF_8)
                        .build()
                        .toString();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(file.bytes());
    }
}
