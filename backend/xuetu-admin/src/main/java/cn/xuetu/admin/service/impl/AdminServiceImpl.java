package cn.xuetu.admin.service.impl;

import cn.xuetu.admin.application.AdminQueryFacade;
import cn.xuetu.admin.dto.ClassInput;
import cn.xuetu.admin.dto.CourseInput;
import cn.xuetu.admin.mapper.AdminRecordMapper;
import cn.xuetu.admin.service.AdminService;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.catalog.entity.TrainingClass;
import cn.xuetu.catalog.mapper.CourseMapper;
import cn.xuetu.catalog.mapper.TrainingClassMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.InstructorSchedulePolicy;
import cn.xuetu.common.contract.SeatQueuePolicy;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.service.EventOutbox;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminServiceImpl implements AdminService {
    private final CourseMapper courses;
    private final TrainingClassMapper classes;
    private final CatalogService catalog;
    private final AdminQueryFacade queries;
    private final AdminRecordMapper recordMapper;
    private final SeatQueuePolicy queue;
    private final InstructorSchedulePolicy instructorSchedule;
    private final EventOutbox outbox;

    public AdminServiceImpl(
            CourseMapper courses,
            TrainingClassMapper classes,
            CatalogService catalog,
            AdminQueryFacade queries,
            AdminRecordMapper recordMapper,
            SeatQueuePolicy queue,
            InstructorSchedulePolicy instructorSchedule,
            EventOutbox outbox) {
        this.courses = courses;
        this.classes = classes;
        this.catalog = catalog;
        this.queries = queries;
        this.recordMapper = recordMapper;
        this.queue = queue;
        this.instructorSchedule = instructorSchedule;
        this.outbox = outbox;
    }

    @Override
    public Map<String, Object> dashboard() {
        var totals = recordMapper.orderTotals();
        var recent = queries.orders(null, null, new PageQuery(1, 5));
        LocalDate today = LocalDate.now();
        long open =
                classes.selectCount(
                        new QueryWrapper<TrainingClass>()
                                .gt("start_date", today)
                                .ge("end_date", today)
                                .apply("taken < capacity"));
        return Map.of(
                "students",
                recordMapper.studentCount(null),
                "courses",
                courses.selectCount(null),
                "classes",
                classes.selectCount(null),
                "orders",
                totals.totalOrders(),
                "paidRevenue",
                totals.paidRevenue(),
                "openClasses",
                open,
                "pendingOrders",
                totals.pendingOrders(),
                "recentOrders",
                recent.items());
    }

    @Transactional
    @Override
    public Course saveCourse(Long id, CourseInput r) {
        Course c = id == null ? new Course() : catalog.course(id);
        c.title = r.title().strip();
        c.category = r.category().strip();
        c.level = r.level();
        c.summary = r.summary();
        c.description = r.description();
        c.audience = r.audience();
        c.syllabus = r.syllabus();
        c.hours = r.hours();
        c.price = r.price();
        c.icon = r.icon();
        c.color = r.color();
        if (id == null) {
            courses.insert(c);
        } else {
            courses.updateById(c);
        }
        outbox.publish(EventRoutes.COURSE_INDEX, c.id);
        return c;
    }

    @Transactional
    @Override
    public ClassView saveClass(Long id, ClassInput r) {
        catalog.course(r.courseId());
        if (r.endDate().isBefore(r.startDate())) {
            throw ApiException.bad("结束日期不可早于开班日期");
        }
        if (!List.of("线上", "线下").contains(r.format())) {
            throw ApiException.bad("授课形式须为线上或线下");
        }
        TrainingClass c = id == null ? new TrainingClass() : classes.lock(id);
        if (c == null) {
            throw ApiException.missing("班级不存在");
        }
        if (id == null) {
            c.taken = 0;
        } else {
            if (c.taken > r.capacity()) {
                throw ApiException.conflict("容量不可小于已占用学位 " + c.taken);
            }
            if (c.taken > 0 && !c.courseId.equals(r.courseId())) {
                throw ApiException.conflict("已有报名的班级不能更换所属课程");
            }
        }
        c.courseId = r.courseId();
        c.name = r.name();
        if (id != null) {
            String assigned = instructorSchedule.assignedName(id);
            if (assigned != null && !assigned.equals(r.instructor())) {
                throw ApiException.conflict("请通过讲师管理更换已分配的授课讲师");
            }
        }
        c.instructor = r.instructor();
        c.location = r.location();
        c.format = r.format();
        c.schedule = r.schedule();
        c.startDate = r.startDate();
        c.endDate = r.endDate();
        c.capacity = r.capacity();
        if (id == null) {
            classes.insert(c);
        } else {
            classes.updateById(c);
            queue.seatsChanged(c.id, c.capacity - c.taken);
        }
        return catalog.view(c);
    }

    @Transactional
    @Override
    public void deleteCourse(long id) {
        if (id <= 8) {
            throw ApiException.conflict("内置演示课程不可删除");
        }
        catalog.course(id);
        if (classes.selectCount(
                        new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<
                                        TrainingClass>()
                                .eq("course_id", id))
                > 0) {
            throw ApiException.conflict("课程包含班级，不能删除");
        }
        try {
            courses.deleteById(id);
            outbox.publish(EventRoutes.COURSE_INDEX, id);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw ApiException.conflict("存在相关业务记录，不能删除课程");
        }
    }

    @Transactional
    @Override
    public void deleteClass(long id) {
        if (id <= 114) {
            throw ApiException.conflict("内置演示班级不可删除");
        }
        var c = classes.lock(id);
        if (c == null) {
            throw ApiException.missing("班级不存在");
        }
        if (c.taken > 0) {
            throw ApiException.conflict("班级已有报名，不能删除");
        }
        try {
            classes.deleteById(id);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw ApiException.conflict("存在历史报名或学习记录，不能删除班级");
        }
    }
}
