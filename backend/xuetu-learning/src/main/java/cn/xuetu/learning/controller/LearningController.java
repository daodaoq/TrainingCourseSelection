package cn.xuetu.learning.controller;

import cn.xuetu.learning.dto.LearningProgressRequest;
import cn.xuetu.learning.dto.LearningView;
import cn.xuetu.learning.service.LearningService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/learning")
public class LearningController {
    private final LearningService learning;

    public LearningController(LearningService learning) {
        this.learning = learning;
    }

    @GetMapping
    public List<LearningView> list(@RequestAttribute("studentId") long student) {
        return learning.list(student);
    }

    @PutMapping("/{id}/progress")
    public LearningView progress(
            @RequestAttribute("studentId") long student,
            @PathVariable long id,
            @Valid @RequestBody LearningProgressRequest p) {
        return learning.updateProgress(student, id, p.progress());
    }
}
