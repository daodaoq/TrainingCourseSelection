package cn.xuetu.instructor.controller;

import cn.xuetu.assessment.dto.AdminExamResult;
import cn.xuetu.instructor.application.TeacherPortalFacade;
import cn.xuetu.instructor.dto.TeacherClassDetail;
import cn.xuetu.instructor.dto.TeacherDashboard;
import cn.xuetu.teaching.dto.AssignmentGradeRequest;
import cn.xuetu.teaching.dto.AssignmentInput;
import cn.xuetu.teaching.dto.LessonInput;
import cn.xuetu.teaching.entity.Assignment;
import cn.xuetu.teaching.entity.Lesson;
import cn.xuetu.teaching.entity.Submission;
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
@RequestMapping("/api/teacher")
public class TeacherPortalController {
    private final TeacherPortalFacade teaching;

    public TeacherPortalController(TeacherPortalFacade teaching) {
        this.teaching = teaching;
    }

    @GetMapping("/dashboard")
    public TeacherDashboard dashboard(@RequestAttribute("studentId") long teacher) {
        return teaching.dashboard(teacher);
    }

    @GetMapping("/classes/{id}")
    public TeacherClassDetail detail(
            @RequestAttribute("studentId") long teacher, @PathVariable long id) {
        return teaching.classDetail(teacher, id);
    }

    @PostMapping("/classes/{classId}/lessons")
    public Lesson addLesson(
            @RequestAttribute("studentId") long teacher,
            @PathVariable long classId,
            @Valid @RequestBody LessonInput request) {
        return teaching.saveLesson(teacher, classId, null, request);
    }

    @PutMapping("/classes/{classId}/lessons/{lessonId}")
    public Lesson editLesson(
            @RequestAttribute("studentId") long teacher,
            @PathVariable long classId,
            @PathVariable long lessonId,
            @Valid @RequestBody LessonInput request) {
        return teaching.saveLesson(teacher, classId, lessonId, request);
    }

    @PostMapping("/classes/{classId}/assignments")
    public Assignment addAssignment(
            @RequestAttribute("studentId") long teacher,
            @PathVariable long classId,
            @Valid @RequestBody AssignmentInput request) {
        return teaching.saveAssignment(teacher, classId, null, request);
    }

    @PutMapping("/classes/{classId}/assignments/{assignmentId}")
    public Assignment editAssignment(
            @RequestAttribute("studentId") long teacher,
            @PathVariable long classId,
            @PathVariable long assignmentId,
            @Valid @RequestBody AssignmentInput request) {
        return teaching.saveAssignment(teacher, classId, assignmentId, request);
    }

    @PostMapping("/submissions/{id}/grade")
    public Submission grade(
            @RequestAttribute("studentId") long teacher,
            @PathVariable long id,
            @Valid @RequestBody AssignmentGradeRequest request) {
        return teaching.grade(teacher, id, request.score(), request.feedback());
    }

    @GetMapping("/classes/{classId}/exams/{paperId}/results")
    public List<AdminExamResult> results(
            @RequestAttribute("studentId") long teacher,
            @PathVariable long classId,
            @PathVariable long paperId) {
        return teaching.examResults(teacher, classId, paperId);
    }
}
