package cn.xuetu.instructor.application;

import cn.xuetu.assessment.dto.AdminExamResult;
import cn.xuetu.instructor.dto.TeacherClassDetail;
import cn.xuetu.instructor.dto.TeacherDashboard;
import cn.xuetu.teaching.dto.AssignmentInput;
import cn.xuetu.teaching.dto.LessonInput;
import cn.xuetu.teaching.entity.Assignment;
import cn.xuetu.teaching.entity.Lesson;
import cn.xuetu.teaching.entity.Submission;
import java.util.List;

public interface TeacherPortalFacade {
    TeacherDashboard dashboard(long accountId);

    TeacherClassDetail classDetail(long accountId, long classId);

    Lesson saveLesson(long accountId, long classId, Long lessonId, LessonInput request);

    Assignment saveAssignment(
            long accountId, long classId, Long assignmentId, AssignmentInput request);

    Submission grade(long accountId, long submissionId, int score, String feedback);

    List<AdminExamResult> examResults(long accountId, long classId, long paperId);
}
