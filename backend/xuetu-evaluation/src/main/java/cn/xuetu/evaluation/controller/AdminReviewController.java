package cn.xuetu.evaluation.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.evaluation.dto.AdminReview;
import cn.xuetu.evaluation.dto.ReviewModerationRequest;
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
@RequestMapping("/api/admin/evaluations")
public class AdminReviewController {
    private final ReviewService reviews;

    public AdminReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @GetMapping
    public PageResult<AdminReview> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reviews.adminList(status, courseId, keyword, new PageQuery(page, size));
    }

    @PostMapping("/{id}/moderate")
    public AdminReview moderate(
            @RequestAttribute("studentId") long adminId,
            @PathVariable long id,
            @Valid @RequestBody ReviewModerationRequest request) {
        return reviews.moderate(adminId, id, request);
    }
}
