package cn.xuetu.enrollment.service;

import cn.xuetu.enrollment.dto.ClassRosterEntry;
import java.util.List;

public interface ClassRosterService {
    List<ClassRosterEntry> enrolled(long classId);

    long countEnrolled(long classId);
}
