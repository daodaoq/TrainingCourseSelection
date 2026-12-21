package cn.xuetu.teaching.controller;

import cn.xuetu.teaching.dto.AssignmentGradeRequest;
import cn.xuetu.teaching.dto.AssignmentInput;
import cn.xuetu.teaching.dto.LessonInput;
import cn.xuetu.teaching.dto.TeachingAdminPlan;
import cn.xuetu.teaching.entity.Assignment;
import cn.xuetu.teaching.entity.Certificate;
import cn.xuetu.teaching.entity.Lesson;
import cn.xuetu.teaching.entity.Submission;
import cn.xuetu.teaching.service.TeachingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/teaching")
public class AdminTeachingController {
    private final TeachingService teaching;

    public AdminTeachingController(TeachingService teaching) {
        this.teaching = teaching;
    }

    @GetMapping("/classes/{classId}")
    public TeachingAdminPlan plan(@PathVariable long classId) {
        return teaching.adminPlan(classId);
    }

    @PostMapping("/lessons")
    public Lesson createLesson(@Valid @RequestBody LessonInput r) {
        return teaching.saveLesson(null, r);
    }

    @PutMapping("/lessons/{id}")
    public Lesson editLesson(@PathVariable long id, @Valid @RequestBody LessonInput r) {
        return teaching.saveLesson(id, r);
    }

    @PostMapping("/assignments")
    public Assignment createAssignment(@Valid @RequestBody AssignmentInput r) {
        return teaching.saveAssignment(null, r);
    }

    @PutMapping("/assignments/{id}")
    public Assignment editAssignment(@PathVariable long id, @Valid @RequestBody AssignmentInput r) {
        return teaching.saveAssignment(id, r);
    }

    @PostMapping("/submissions/{id}/grade")
    public Submission grade(
            @RequestAttribute("studentId") long admin,
            @PathVariable long id,
            @Valid @RequestBody AssignmentGradeRequest r) {
        return teaching.grade(admin, id, r.score(), r.feedback());
    }

    @GetMapping("/certificates")
    public List<Certificate> certificates() {
        return teaching.allCertificates();
    }
}
