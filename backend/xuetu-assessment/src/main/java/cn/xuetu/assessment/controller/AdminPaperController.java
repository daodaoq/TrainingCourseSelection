package cn.xuetu.assessment.controller;

import cn.xuetu.assessment.dto.AdminExamResult;
import cn.xuetu.assessment.dto.PaperRequest;
import cn.xuetu.assessment.dto.PaperView;
import cn.xuetu.assessment.service.ExamService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/assessment/papers")
public class AdminPaperController {
    private final ExamService exams;

    public AdminPaperController(ExamService exams) {
        this.exams = exams;
    }

    @GetMapping
    public List<PaperView> list(@RequestParam(required = false) Long classId) {
        return exams.papers(classId);
    }

    @PostMapping
    public ResponseEntity<PaperView> create(@Valid @RequestBody PaperRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exams.savePaper(null, request));
    }

    @PutMapping("/{id}")
    public PaperView update(@PathVariable long id, @Valid @RequestBody PaperRequest request) {
        return exams.savePaper(id, request);
    }

    @PostMapping("/{id}/publish")
    public PaperView publish(@PathVariable long id) {
        return exams.publish(id);
    }

    @PostMapping("/{id}/close")
    public PaperView close(@PathVariable long id) {
        return exams.close(id);
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> delete(@PathVariable long id) {
        exams.deleteDraft(id);
        return Map.of("success", true);
    }

    @GetMapping("/{id}/results")
    public List<AdminExamResult> results(@PathVariable long id) {
        return exams.results(id);
    }
}
