package cn.xuetu.evaluation.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.evaluation.application.ReviewFacade;
import cn.xuetu.evaluation.dto.ClassReviewOverview;
import cn.xuetu.evaluation.dto.PublicReview;
import cn.xuetu.evaluation.dto.ReviewReplyRequest;
import cn.xuetu.evaluation.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/classes/{classId}/evaluations")
public class TeacherReviewController {
    private final ReviewFacade facade;
    private final ReviewService reviews;

    public TeacherReviewController(ReviewFacade facade, ReviewService reviews) {
        this.facade = facade;
        this.reviews = reviews;
    }

    @GetMapping
    public ClassReviewOverview overview(
            @RequestAttribute("studentId") long instructorId,
            @PathVariable long classId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return facade.classOverview(instructorId, classId, new PageQuery(page, size));
    }

    @PostMapping("/{id}/reply")
    public PublicReview reply(
            @RequestAttribute("studentId") long instructorId,
            @PathVariable long classId,
            @PathVariable long id,
            @Valid @RequestBody ReviewReplyRequest request) {
        return reviews.reply(instructorId, classId, id, request.content());
    }
}
