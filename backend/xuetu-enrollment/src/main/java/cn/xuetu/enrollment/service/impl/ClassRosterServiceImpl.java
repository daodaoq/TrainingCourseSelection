package cn.xuetu.enrollment.service.impl;

import cn.xuetu.enrollment.dto.ClassRosterEntry;
import cn.xuetu.enrollment.mapper.ClassRosterMapper;
import cn.xuetu.enrollment.service.ClassRosterService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ClassRosterServiceImpl implements ClassRosterService {
    private final ClassRosterMapper roster;

    public ClassRosterServiceImpl(ClassRosterMapper roster) {
        this.roster = roster;
    }

    @Override
    public List<ClassRosterEntry> enrolled(long classId) {
        return roster.enrolled(classId);
    }

    @Override
    public long countEnrolled(long classId) {
        return roster.countEnrolled(classId);
    }
}
