package cn.xuetu.teaching.service;

import cn.xuetu.teaching.dto.AssignmentInput;
import cn.xuetu.teaching.dto.AssignmentView;
import cn.xuetu.teaching.dto.CertificateEligibility;
import cn.xuetu.teaching.dto.LessonInput;
import cn.xuetu.teaching.dto.TeachingAdminPlan;
import cn.xuetu.teaching.dto.TeachingTrack;
import cn.xuetu.teaching.entity.Assignment;
import cn.xuetu.teaching.entity.Certificate;
import cn.xuetu.teaching.entity.Lesson;
import cn.xuetu.teaching.entity.Submission;
import java.util.List;

/** Business service contract. */
public interface TeachingService {
    List<TeachingTrack> tracks(long student);

    TeachingTrack checkIn(long student, long lessonId);

    AssignmentView submit(long student, long assignmentId, String content);

    List<Certificate> certificates(long student);

    CertificateEligibility certificateEligibility(long student, long recordId);

    Certificate issue(long student, long recordId);

    TeachingAdminPlan adminPlan(long classId);

    long lessonClass(long lessonId);

    long assignmentClass(long assignmentId);

    long submissionClass(long submissionId);

    Lesson saveLesson(Long id, LessonInput r);

    Assignment saveAssignment(Long id, AssignmentInput r);

    Submission grade(long admin, long id, int score, String feedback);

    List<Certificate> allCertificates();
}
