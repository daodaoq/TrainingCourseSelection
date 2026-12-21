package cn.xuetu.evaluation.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.evaluation.application.ReviewFacade;
import cn.xuetu.evaluation.dto.CourseReviewOverview;
import cn.xuetu.evaluation.dto.OwnReview;
import cn.xuetu.evaluation.dto.ReviewRequest;
import cn.xuetu.evaluation.service.ReviewService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/evaluations")
public class ReviewController {
    private final ReviewFacade facade;
    private final ReviewService reviews;

    public ReviewController(ReviewFacade facade, ReviewService reviews) {
        this.facade = facade;
        this.reviews = reviews;
    }

    @GetMapping("/courses/{courseId}")
    public CourseReviewOverview overview(
            @RequestAttribute("studentId") long studentId,
            @PathVariable long courseId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "6") int size) {
        return facade.courseOverview(studentId, courseId, new PageQuery(page, size));
    }

    @GetMapping("/mine")
    public List<OwnReview> mine(@RequestAttribute("studentId") long studentId) {
        return reviews.mine(studentId);
    }

    @PutMapping("/courses/{courseId}")
    public OwnReview submit(
            @RequestAttribute("studentId") long studentId,
            @PathVariable long courseId,
            @Valid @RequestBody ReviewRequest request) {
        return reviews.submit(studentId, courseId, request);
    }
}
