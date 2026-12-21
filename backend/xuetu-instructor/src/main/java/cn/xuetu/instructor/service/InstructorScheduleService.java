package cn.xuetu.instructor.service;

import cn.xuetu.common.contract.InstructorSchedulePolicy;

public interface InstructorScheduleService extends InstructorSchedulePolicy {
    void checkAssignment(long instructorId, long classId);
}
