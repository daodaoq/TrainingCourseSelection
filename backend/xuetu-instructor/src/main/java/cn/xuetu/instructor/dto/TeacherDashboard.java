package cn.xuetu.instructor.dto;

import cn.xuetu.catalog.dto.ClassView;
import java.util.List;

public record TeacherDashboard(
        String displayName,
        String specialty,
        long classCount,
        long studentCount,
        long pendingAssignments,
        long lessonCount,
        List<ClassView> classes) {}
