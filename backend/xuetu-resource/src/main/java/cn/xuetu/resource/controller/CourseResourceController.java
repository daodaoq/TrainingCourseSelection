package cn.xuetu.resource.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.resource.dto.ResourceDownload;
import cn.xuetu.resource.dto.ResourceMetadata;
import cn.xuetu.resource.dto.ResourceOptions;
import cn.xuetu.resource.dto.ResourceView;
import cn.xuetu.resource.service.CourseResourceService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping({
    "/api/course-resources",
    "/api/admin/course-resources",
    "/api/teacher/course-resources"
})
public class CourseResourceController {
    private final CourseResourceService resources;

    public CourseResourceController(CourseResourceService resources) {
        this.resources = resources;
    }

    @GetMapping("/options")
    public ResourceOptions options(@RequestAttribute("studentId") long account) {
        return resources.options(account);
    }

    @GetMapping("/classes/{classId}/lessons")
    public List<ResourceOptions.LessonOption> lessons(
            @RequestAttribute("studentId") long account, @PathVariable long classId) {
        return resources.lessons(account, classId);
    }

    @GetMapping
    public PageResult<ResourceView> list(
            @RequestAttribute("studentId") long account,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Long lessonId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String state,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size) {
        return resources.list(
                account, courseId, classId, lessonId, keyword, state, new PageQuery(page, size));
    }

    @GetMapping("/{id}")
    public ResourceView detail(@RequestAttribute("studentId") long account, @PathVariable long id) {
        return resources.detail(account, id);
    }

    @PostMapping
    public ResourceView upload(
            @RequestAttribute("studentId") long account,
            @RequestParam long courseId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Long lessonId,
            @RequestParam String title,
            @RequestParam(defaultValue = "") String description,
            @RequestParam String category,
            @RequestParam("file") MultipartFile file) {
        return resources.upload(
                account,
                courseId,
                classId,
                lessonId,
                new ResourceMetadata(title, description, category),
                file);
    }

    @PutMapping("/{id}")
    public ResourceView update(
            @RequestAttribute("studentId") long account,
            @PathVariable long id,
            @Valid @RequestBody ResourceMetadata metadata) {
        return resources.update(account, id, metadata);
    }

    @PostMapping("/{id}/publish")
    public ResourceView publish(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        return resources.publish(account, id);
    }

    @PostMapping("/{id}/withdraw")
    public ResourceView withdraw(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        return resources.withdraw(account, id);
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> delete(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        resources.delete(account, id);
        return Map.of("success", true);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        return response(resources.download(account, id, false), false);
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<byte[]> preview(
            @RequestAttribute("studentId") long account, @PathVariable long id) {
        return response(resources.download(account, id, true), true);
    }

    private ResponseEntity<byte[]> response(ResourceDownload file, boolean preview) {
        return ResponseEntity.ok()
                .contentType(
                        preview
                                ? MediaType.parseMediaType(file.mediaType())
                                : MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        (preview ? ContentDisposition.inline() : ContentDisposition.attachment())
                                .filename(file.name(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "sandbox; default-src 'none'")
                .body(file.bytes());
    }
}
