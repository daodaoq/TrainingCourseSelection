package cn.xuetu.admin.controller;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.dto.KnowledgeDocumentView;
import cn.xuetu.knowledge.dto.KnowledgeImportRequest;
import cn.xuetu.knowledge.dto.KnowledgeStatus;
import cn.xuetu.knowledge.service.KnowledgeService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/knowledge")
public class AdminKnowledgeController {
    private final KnowledgeService knowledge;

    public AdminKnowledgeController(KnowledgeService knowledge) {
        this.knowledge = knowledge;
    }

    @GetMapping("/documents")
    public List<KnowledgeDocumentView> documents() {
        return knowledge.docs(0);
    }

    @GetMapping("/status")
    public KnowledgeStatus status() {
        return knowledge.status(0);
    }

    @PostMapping("/documents")
    public ResponseEntity<KnowledgeDocumentView> add(
            @Valid @RequestBody KnowledgeImportRequest request) {
        var doc = knowledge.add(0, request.title(), request.source(), request.body());
        return ResponseEntity.status(HttpStatus.CREATED).body(doc);
    }

    @DeleteMapping("/documents/{id}")
    public Map<String, Boolean> remove(@PathVariable long id) {
        if (id <= 5) {
            throw ApiException.conflict("内置教学规则文档不可删除");
        }
        knowledge.delete(0, id);
        return Map.of("success", true);
    }

    @GetMapping("/documents/{id}/chunks")
    public java.util.List<cn.xuetu.knowledge.dto.KnowledgeChunkView> chunks(@PathVariable long id) {
        return knowledge.chunks(0, id);
    }

    @PostMapping("/documents/{id}/reindex")
    public KnowledgeDocumentView reindex(@PathVariable long id) {
        return knowledge.reindex(0, id);
    }
}
