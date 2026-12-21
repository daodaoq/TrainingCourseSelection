package cn.xuetu.teaching.dto;

import cn.xuetu.teaching.entity.Assignment;
import cn.xuetu.teaching.entity.Lesson;
import java.util.List;

public record TeachingAdminPlan(
        Long classId,
        String className,
        List<Lesson> lessons,
        List<Assignment> assignments,
        List<SubmissionView> submissions,
        int totalCompletions) {}
