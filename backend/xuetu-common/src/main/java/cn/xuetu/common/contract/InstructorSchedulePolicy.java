package cn.xuetu.common.contract;

import java.time.LocalDateTime;

/** Ensures class and instructor lesson schedules cannot overlap. */
public interface InstructorSchedulePolicy {
    void checkLesson(long classId, Long excludedLessonId, LocalDateTime start, LocalDateTime end);

    String assignedName(long classId);
}
