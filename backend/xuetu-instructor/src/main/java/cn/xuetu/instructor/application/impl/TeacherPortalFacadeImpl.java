package cn.xuetu.instructor.application.impl;

import cn.xuetu.assessment.dto.AdminExamResult;
import cn.xuetu.assessment.service.ExamService;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.service.ClassRosterService;
import cn.xuetu.instructor.application.TeacherPortalFacade;
import cn.xuetu.instructor.dto.TeacherClassDetail;
import cn.xuetu.instructor.dto.TeacherDashboard;
import cn.xuetu.instructor.service.InstructorService;
import cn.xuetu.teaching.dto.AssignmentInput;
import cn.xuetu.teaching.dto.LessonInput;
import cn.xuetu.teaching.entity.Assignment;
import cn.xuetu.teaching.entity.Lesson;
import cn.xuetu.teaching.entity.Submission;
import cn.xuetu.teaching.service.TeachingService;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TeacherPortalFacadeImpl implements TeacherPortalFacade {
    private final InstructorService instructors;
    private final CatalogService catalog;
    private final TeachingService teaching;
    private final ExamService exams;
    private final ClassRosterService roster;

    public TeacherPortalFacadeImpl(
            InstructorService instructors,
            CatalogService catalog,
            TeachingService teaching,
            ExamService exams,
            ClassRosterService roster) {
        this.instructors = instructors;
        this.catalog = catalog;
        this.teaching = teaching;
        this.exams = exams;
        this.roster = roster;
    }

    @Override
    public TeacherDashboard dashboard(long accountId) {
        var profile = instructors.profile(accountId);
        long studentsCount = 0;
        long pending = 0;
        long lessonsCount = 0;
        for (var trainingClass : profile.classes()) {
            studentsCount += roster.countEnrolled(trainingClass.id());
            var plan = teaching.adminPlan(trainingClass.id());
            pending +=
                    plan.submissions().stream()
                            .filter(s -> "SUBMITTED".equals(s.submission().status))
                            .count();
            lessonsCount += plan.lessons().size();
        }
        return new TeacherDashboard(
                profile.displayName(),
                profile.specialty(),
                profile.classes().size(),
                studentsCount,
                pending,
                lessonsCount,
                profile.classes());
    }

    @Override
    public TeacherClassDetail classDetail(long accountId, long classId) {
        instructors.requireClass(accountId, classId);
        return new TeacherClassDetail(
                catalog.classView(classId),
                teaching.adminPlan(classId),
                roster.enrolled(classId),
                exams.papers(classId));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Lesson saveLesson(long accountId, long classId, Long lessonId, LessonInput request) {
        instructors.requireClassForUpdate(accountId, classId);
        if (request.classId() != classId) {
            throw ApiException.bad("课时班级不一致");
        }
        if (lessonId != null && teaching.lessonClass(lessonId) != classId) {
            throw ApiException.missing("课时不存在");
        }
        return teaching.saveLesson(lessonId, request);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Assignment saveAssignment(
            long accountId, long classId, Long assignmentId, AssignmentInput request) {
        instructors.requireClassForUpdate(accountId, classId);
        if (request.classId() != classId) {
            throw ApiException.bad("作业班级不一致");
        }
        if (assignmentId != null && teaching.assignmentClass(assignmentId) != classId) {
            throw ApiException.missing("作业不存在");
        }
        return teaching.saveAssignment(assignmentId, request);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Submission grade(long accountId, long submissionId, int score, String feedback) {
        instructors.requireClassForUpdate(accountId, teaching.submissionClass(submissionId));
        return teaching.grade(accountId, submissionId, score, feedback);
    }

    @Override
    public List<AdminExamResult> examResults(long accountId, long classId, long paperId) {
        instructors.requireClass(accountId, classId);
        if (exams.papers(classId).stream().noneMatch(p -> p.paper().id == paperId)) {
            throw ApiException.missing("考试不存在");
        }
        return exams.results(paperId);
    }
}
