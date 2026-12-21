package cn.xuetu.assessment.controller;

import cn.xuetu.assessment.dto.AttemptView;
import cn.xuetu.assessment.dto.StudentExamView;
import cn.xuetu.assessment.dto.SubmitExamRequest;
import cn.xuetu.assessment.service.ExamService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assessment")
public class ExamController {
    private final ExamService exams;

    public ExamController(ExamService exams) {
        this.exams = exams;
    }

    @GetMapping("/exams")
    public List<StudentExamView> list(@RequestAttribute("studentId") long student) {
        return exams.myExams(student);
    }

    @PostMapping("/exams/{id}/start")
    public AttemptView start(@RequestAttribute("studentId") long student, @PathVariable long id) {
        return exams.start(student, id);
    }

    @GetMapping("/attempts/{id}")
    public AttemptView attempt(@RequestAttribute("studentId") long student, @PathVariable long id) {
        return exams.attempt(student, id);
    }

    @PostMapping("/attempts/{id}/submit")
    public AttemptView submit(
            @RequestAttribute("studentId") long student,
            @PathVariable long id,
            @Valid @RequestBody SubmitExamRequest request) {
        return exams.submit(student, id, request.answers());
    }
}
