package cn.xuetu.teaching.dto;

import java.util.List;

public record TeachingCenterView(
        int trackCount,
        long completedLessons,
        long availableCheckIns,
        long pendingAssignments,
        long issuedCertificates,
        List<TeachingTrack> tracks) {}
