package cn.xuetu.knowledge.controller;

import cn.xuetu.knowledge.dto.ImportJobView;
import cn.xuetu.knowledge.service.KnowledgeImportService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class KnowledgeImportController {
    private final KnowledgeImportService imports;

    public KnowledgeImportController(KnowledgeImportService imports) {
        this.imports = imports;
    }

    @PostMapping("/api/knowledge/imports")
    public ResponseEntity<ImportJobView> upload(
            @RequestAttribute("studentId") long student,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String title) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(imports.upload(student, file, title));
    }

    @GetMapping("/api/knowledge/imports")
    public List<ImportJobView> jobs(@RequestAttribute("studentId") long student) {
        return imports.jobs(student);
    }

    @PostMapping("/api/knowledge/imports/{id}/retry")
    public ImportJobView retry(@RequestAttribute("studentId") long student, @PathVariable long id) {
        return imports.retry(student, id);
    }

    @PostMapping("/api/admin/knowledge/imports")
    public ResponseEntity<ImportJobView> officialUpload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String title) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(imports.upload(0, file, title));
    }

    @GetMapping("/api/admin/knowledge/imports")
    public List<ImportJobView> officialJobs() {
        return imports.jobs(0);
    }

    @PostMapping("/api/admin/knowledge/imports/{id}/retry")
    public ImportJobView retryOfficial(@PathVariable long id) {
        return imports.retry(0, id);
    }
}
