package cn.xuetu.assessment.service;

import cn.xuetu.assessment.dto.AdminExamResult;
import cn.xuetu.assessment.dto.AnswerInput;
import cn.xuetu.assessment.dto.AttemptView;
import cn.xuetu.assessment.dto.PaperRequest;
import cn.xuetu.assessment.dto.PaperView;
import cn.xuetu.assessment.dto.StudentExamView;
import cn.xuetu.common.contract.AssessmentGate;
import java.util.List;

public interface ExamService extends AssessmentGate {
    List<PaperView> papers(Long classId);

    PaperView savePaper(Long id, PaperRequest request);

    PaperView publish(long paperId);

    PaperView close(long paperId);

    void deleteDraft(long paperId);

    List<AdminExamResult> results(long paperId);

    List<StudentExamView> myExams(long studentId);

    AttemptView start(long studentId, long paperId);

    AttemptView attempt(long studentId, long attemptId);

    AttemptView submit(long studentId, long attemptId, List<AnswerInput> answers);

    List<Long> expiredAttemptIds();

    void expire(long attemptId);
}
