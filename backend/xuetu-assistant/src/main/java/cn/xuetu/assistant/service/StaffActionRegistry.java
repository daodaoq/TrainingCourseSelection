package cn.xuetu.assistant.service;

import cn.xuetu.assistant.dto.ActionCard;

public interface StaffActionRegistry {
    ActionCard publishExam(long account, long paperId);

    ActionCard assignInstructor(long account, long instructorId, long classId);

    ActionCard createAssignment(
            long account,
            long classId,
            String title,
            String instructions,
            String deadline,
            int maxScore);

    ActionCard gradeSubmission(
            long account, long classId, long submissionId, int score, String feedback);

    ActionCard resourceState(long account, long id, boolean publish);

    Object confirm(long account, String role, String token);
}
