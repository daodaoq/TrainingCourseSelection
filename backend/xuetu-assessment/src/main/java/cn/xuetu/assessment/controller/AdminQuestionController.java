package cn.xuetu.assessment.controller;

import cn.xuetu.assessment.dto.QuestionRequest;
import cn.xuetu.assessment.dto.QuestionView;
import cn.xuetu.assessment.service.QuestionBankService;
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
@RequestMapping("/api/admin/assessment/questions")
public class AdminQuestionController {
    private final QuestionBankService questions;

    public AdminQuestionController(QuestionBankService questions) {
        this.questions = questions;
    }

    @GetMapping
    public List<QuestionView> list(@RequestParam(required = false) Long courseId) {
        return questions.list(courseId);
    }

    @PostMapping
    public ResponseEntity<QuestionView> create(@Valid @RequestBody QuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(questions.save(null, request));
    }

    @PutMapping("/{id}")
    public QuestionView update(@PathVariable long id, @Valid @RequestBody QuestionRequest request) {
        return questions.save(id, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> remove(@PathVariable long id) {
        questions.delete(id);
        return Map.of("success", true);
    }
}
