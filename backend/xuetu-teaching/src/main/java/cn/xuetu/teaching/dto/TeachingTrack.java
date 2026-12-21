package cn.xuetu.teaching.dto;

import cn.xuetu.learning.dto.LearningView;
import java.util.List;

public record TeachingTrack(
        LearningView record,
        List<LessonView> lessons,
        List<AssignmentView> assignments,
        CertificateEligibility certificate) {}
