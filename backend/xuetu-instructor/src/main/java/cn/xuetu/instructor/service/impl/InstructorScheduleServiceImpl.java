package cn.xuetu.instructor.service.impl;

import cn.xuetu.catalog.mapper.TrainingClassMapper;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.instructor.entity.InstructorClass;
import cn.xuetu.instructor.mapper.InstructorClassMapper;
import cn.xuetu.instructor.mapper.InstructorMapper;
import cn.xuetu.instructor.service.InstructorScheduleService;
import cn.xuetu.teaching.entity.Lesson;
import cn.xuetu.teaching.mapper.LessonMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import org.springframework.stereotype.Service;

@Service
public class InstructorScheduleServiceImpl implements InstructorScheduleService {
    private final InstructorMapper instructors;
    private final InstructorClassMapper links;
    private final TrainingClassMapper classes;
    private final LessonMapper lessons;

    public InstructorScheduleServiceImpl(
            InstructorMapper instructors,
            InstructorClassMapper links,
            TrainingClassMapper classes,
            LessonMapper lessons) {
        this.instructors = instructors;
        this.links = links;
        this.classes = classes;
        this.lessons = lessons;
    }

    @Override
    public String assignedName(long classId) {
        var link = links.lock(classId);
        if (link == null || link.instructorId == null) {
            return null;
        }
        var instructor = instructors.selectById(link.instructorId);
        return instructor == null ? null : instructor.displayName;
    }

    @Override
    public void checkLesson(
            long classId, Long excludedLessonId, LocalDateTime start, LocalDateTime end) {
        if (classes.lock(classId) == null) {
            throw ApiException.missing("班级不存在");
        }
        var ids = new ArrayList<Long>();
        ids.add(classId);
        var link = links.lock(classId);
        if (link != null && link.instructorId != null) {
            instructors.lock(link.instructorId);
            links
                    .selectList(
                            new QueryWrapper<InstructorClass>()
                                    .eq("instructor_id", link.instructorId))
                    .stream()
                    .map(x -> x.classId)
                    .filter(id -> id != classId)
                    .forEach(ids::add);
        }
        var query =
                new QueryWrapper<Lesson>()
                        .in("class_id", ids)
                        .lt("start_at", end)
                        .gt("end_at", start);
        if (excludedLessonId != null) {
            query.ne("id", excludedLessonId);
        }
        if (lessons.selectCount(query) > 0) {
            throw ApiException.conflict("该班级或讲师已有重叠课时，请调整授课时间");
        }
    }

    @Override
    public void checkAssignment(long instructorId, long classId) {
        var otherClassIds =
                links
                        .selectList(
                                new QueryWrapper<InstructorClass>()
                                        .eq("instructor_id", instructorId)
                                        .ne("class_id", classId))
                        .stream()
                        .map(x -> x.classId)
                        .toList();
        if (otherClassIds.isEmpty()) {
            return;
        }
        for (Lesson lesson :
                lessons.selectList(new QueryWrapper<Lesson>().eq("class_id", classId))) {
            if (lessons.selectCount(
                            new QueryWrapper<Lesson>()
                                    .in("class_id", otherClassIds)
                                    .lt("start_at", lesson.endAt)
                                    .gt("end_at", lesson.startAt))
                    > 0) {
                throw ApiException.conflict("讲师已有与当前班级重叠的授课安排");
            }
        }
    }
}
