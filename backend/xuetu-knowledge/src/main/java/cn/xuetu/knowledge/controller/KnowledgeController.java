package cn.xuetu.knowledge.controller;

import cn.xuetu.knowledge.dto.KnowledgeChunkView;
import cn.xuetu.knowledge.dto.KnowledgeDocumentView;
import cn.xuetu.knowledge.dto.KnowledgeImportRequest;
import cn.xuetu.knowledge.dto.KnowledgeQueryRequest;
import cn.xuetu.knowledge.dto.KnowledgeSearch;
import cn.xuetu.knowledge.dto.KnowledgeStatus;
import cn.xuetu.knowledge.service.KnowledgeService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {
    private final KnowledgeService service;

    public KnowledgeController(KnowledgeService service) {
        this.service = service;
    }

    @GetMapping("/documents")
    public List<KnowledgeDocumentView> docs(@RequestAttribute("studentId") long student) {
        return service.docs(student);
    }

    @GetMapping("/status")
    public KnowledgeStatus status(@RequestAttribute("studentId") long student) {
        return service.status(student);
    }

    @PostMapping("/documents")
    public KnowledgeDocumentView add(
            @RequestAttribute("studentId") long student,
            @Valid @RequestBody KnowledgeImportRequest r) {
        return service.add(student, r.title(), r.source(), r.body());
    }

    @DeleteMapping("/documents/{id}")
    public Map<String, Boolean> delete(
            @RequestAttribute("studentId") long student, @PathVariable long id) {
        service.delete(student, id);
        return Map.of("success", true);
    }

    @PostMapping("/search")
    public KnowledgeSearch search(
            @RequestAttribute("studentId") long student,
            @Valid @RequestBody KnowledgeQueryRequest q) {
        return service.search(student, q.query(), q.limit() == null ? 4 : q.limit());
    }

    @GetMapping("/documents/{id}/chunks")
    public java.util.List<KnowledgeChunkView> chunks(
            @RequestAttribute("studentId") long student, @PathVariable long id) {
        return service.chunks(student, id);
    }

    @PostMapping("/documents/{id}/reindex")
    public KnowledgeDocumentView reindex(
            @RequestAttribute("studentId") long student, @PathVariable long id) {
        return service.reindex(student, id);
    }
}
