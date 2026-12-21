package cn.xuetu.assessment.dto;

import cn.xuetu.assessment.entity.ExamPaper;
import java.util.List;

public record PaperView(
        ExamPaper paper,
        String className,
        String courseTitle,
        List<PaperItemRequest> items,
        long attempts,
        long passedAttempts) {}
