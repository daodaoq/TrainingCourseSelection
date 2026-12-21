package cn.xuetu.assessment.job;

import cn.xuetu.assessment.service.ExamService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExamMaintenance {
    private static final Logger log = LoggerFactory.getLogger(ExamMaintenance.class);
    private final ExamService exams;

    public ExamMaintenance(ExamService exams) {
        this.exams = exams;
    }

    @Scheduled(fixedDelayString = "${app.exam-expiry-scan-ms:30000}")
    public void expire() {
        for (long id : exams.expiredAttemptIds()) {
            try {
                exams.expire(id);
            } catch (Exception exception) {
                log.warn("Exam expiry failed for attempt {}", id, exception);
            }
        }
    }
}
