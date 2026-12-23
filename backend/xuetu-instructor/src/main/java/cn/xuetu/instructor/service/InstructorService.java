package cn.xuetu.instructor.service;

import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.instructor.dto.InstructorCreateRequest;
import cn.xuetu.instructor.dto.InstructorUpdateRequest;
import cn.xuetu.instructor.dto.InstructorView;
import java.util.List;

public interface InstructorService {
    List<InstructorView> list();

    InstructorView create(InstructorCreateRequest request);

    InstructorView update(long id, InstructorUpdateRequest request);

    InstructorView setActive(long id, boolean active);

    InstructorView assign(long instructorId, long classId);

    InstructorView assignUnassigned(long instructorId, long classId);

    void unassign(long classId);

    InstructorView profile(long accountId);

    List<ClassView> myClasses(long accountId);

    void requireClass(long accountId, long classId);

    void requireClassForUpdate(long accountId, long classId);
}
