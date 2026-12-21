package cn.xuetu.instructor.dto;

import cn.xuetu.assessment.dto.PaperView;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.enrollment.dto.ClassRosterEntry;
import cn.xuetu.teaching.dto.TeachingAdminPlan;
import java.util.List;

public record TeacherClassDetail(
        ClassView trainingClass,
        TeachingAdminPlan plan,
        List<ClassRosterEntry> students,
        List<PaperView> exams) {}
