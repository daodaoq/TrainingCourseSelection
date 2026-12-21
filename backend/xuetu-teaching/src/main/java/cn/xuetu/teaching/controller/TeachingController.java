package cn.xuetu.teaching.controller;

import cn.xuetu.teaching.application.TeachingCenterFacade;
import cn.xuetu.teaching.dto.AssignmentSubmissionRequest;
import cn.xuetu.teaching.dto.AssignmentView;
import cn.xuetu.teaching.dto.CertificateEligibility;
import cn.xuetu.teaching.dto.TeachingCenterView;
import cn.xuetu.teaching.dto.TeachingTrack;
import cn.xuetu.teaching.entity.Certificate;
import cn.xuetu.teaching.service.TeachingService;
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
@RequestMapping("/api/teaching")
public class TeachingController {
    private final TeachingService teaching;
    private final TeachingCenterFacade facade;

    public TeachingController(TeachingService teaching, TeachingCenterFacade facade) {
        this.teaching = teaching;
        this.facade = facade;
    }

    @GetMapping("/overview")
    public TeachingCenterView overview(@RequestAttribute("studentId") long student) {
        return facade.overview(student);
    }

    @GetMapping("/tracks")
    public List<TeachingTrack> tracks(@RequestAttribute("studentId") long student) {
        return teaching.tracks(student);
    }

    @PostMapping("/lessons/{id}/check-in")
    public TeachingTrack checkIn(
            @RequestAttribute("studentId") long student, @PathVariable long id) {
        return teaching.checkIn(student, id);
    }

    @PostMapping("/assignments/{id}/submit")
    public AssignmentView submit(
            @RequestAttribute("studentId") long student,
            @PathVariable long id,
            @Valid @RequestBody AssignmentSubmissionRequest r) {
        return teaching.submit(student, id, r.content());
    }

    @GetMapping("/certificates")
    public List<Certificate> certificates(@RequestAttribute("studentId") long student) {
        return teaching.certificates(student);
    }

    @GetMapping("/certificates/eligibility/{recordId}")
    public CertificateEligibility eligibility(
            @RequestAttribute("studentId") long student, @PathVariable long recordId) {
        return teaching.certificateEligibility(student, recordId);
    }

    @PostMapping("/certificates/{recordId}/issue")
    public Certificate issue(
            @RequestAttribute("studentId") long student, @PathVariable long recordId) {
        return teaching.issue(student, recordId);
    }
}
