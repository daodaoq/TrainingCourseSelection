package cn.xuetu.waitlist.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.catalog.mapper.TrainingClassMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.dto.OrderView;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.waitlist.dto.WaitlistView;
import cn.xuetu.waitlist.entity.WaitlistEntry;
import cn.xuetu.waitlist.mapper.WaitlistMapper;
import cn.xuetu.waitlist.service.WaitlistPolicy;
import cn.xuetu.waitlist.service.WaitlistService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WaitlistServiceImpl implements WaitlistService {
    private final WaitlistMapper entries;
    private final WaitlistPolicy policy;
    private final TrainingClassMapper classes;
    private final CatalogService catalog;
    private final StudentMapper students;
    private final EnrollmentService orders;

    public WaitlistServiceImpl(
            WaitlistMapper entries,
            WaitlistPolicy policy,
            TrainingClassMapper classes,
            CatalogService catalog,
            StudentMapper students,
            EnrollmentService orders) {
        this.entries = entries;
        this.policy = policy;
        this.classes = classes;
        this.catalog = catalog;
        this.students = students;
        this.orders = orders;
    }

    private WaitlistView view(WaitlistEntry e) {
        var c = catalog.classView(e.classId);
        var queue = policy.active(e.classId);
        int rank = 0;
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).id.equals(e.id)) {
                rank = i + 1;
                break;
            }
        }
        return new WaitlistView(
                e.id,
                e.classId,
                c.courseId(),
                c.courseTitle(),
                c.name(),
                students.selectById(e.studentId).displayName,
                e.status,
                rank,
                c.remaining(),
                e.offeredAt,
                e.expiresAt,
                e.orderId,
                e.createdAt);
    }

    @Override
    public List<WaitlistView> list(long student) {
        return entries
                .selectList(
                        new QueryWrapper<WaitlistEntry>()
                                .eq("student_id", student)
                                .orderByDesc("created_at", "id"))
                .stream()
                .map(this::view)
                .toList();
    }

    @Override
    public List<WaitlistView> all(String status) {
        var q = new QueryWrapper<WaitlistEntry>();
        if (status != null && !status.isBlank()) {
            q.eq("status", status);
        }
        return entries.selectList(q.orderByDesc("created_at", "id")).stream()
                .map(this::view)
                .toList();
    }

    private WaitlistEntry owned(long student, long id) {
        var e = entries.selectById(id);
        if (e == null || e.studentId != student) {
            throw ApiException.missing("候补记录不存在");
        }
        return e;
    }

    @Transactional
    @Override
    public WaitlistView join(long student, long classId) {
        students.lock(student);
        var c = classes.lock(classId);
        if (c == null) {
            throw ApiException.missing("班级不存在");
        }
        if (!c.startDate.isAfter(LocalDate.now())) {
            throw ApiException.conflict("班级已开课");
        }
        if (orders.list(student, null).stream()
                .anyMatch(
                        o ->
                                o.courseId().equals(c.courseId)
                                        && List.of("PENDING", "PAID").contains(o.status()))) {
            throw ApiException.conflict("你已报名该课程，无需候补");
        }
        policy.refresh(classId, c.capacity - c.taken);
        var existing =
                policy.activeLocked(classId).stream()
                        .filter(e -> e.studentId == student)
                        .findFirst();
        if (existing.isPresent()) {
            return view(existing.get());
        }
        if (c.capacity - c.taken > policy.activeLocked(classId).size()) {
            throw ApiException.conflict("该班级有可直接报名的学位");
        }
        WaitlistEntry e = new WaitlistEntry();
        e.studentId = student;
        e.classId = classId;
        e.status = "WAITING";
        e.createdAt = LocalDateTime.now();
        e.updatedAt = e.createdAt;
        entries.insert(e);
        policy.refresh(classId, c.capacity - c.taken);
        return view(entries.selectById(e.id));
    }

    @Transactional
    @Override
    public WaitlistView cancel(long student, long id) {
        students.lock(student);
        var e = owned(student, id);
        var c = classes.lock(e.classId);
        e = owned(student, id);
        if (!List.of("WAITING", "OFFERED").contains(e.status)) {
            throw ApiException.conflict("候补记录已结束");
        }
        e.status = "CANCELLED";
        e.updatedAt = LocalDateTime.now();
        entries.updateById(e);
        policy.refresh(c.id, c.capacity - c.taken);
        return view(e);
    }

    @Transactional
    @Override
    public OrderView claim(long student, long id) {
        students.lock(student);
        var e = owned(student, id);
        var c = classes.lock(e.classId);
        policy.refresh(c.id, c.capacity - c.taken);
        e = owned(student, id);
        if (!e.status.equals("OFFERED")
                || e.expiresAt == null
                || !e.expiresAt.isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("暂无可领取的候补学位");
        }
        return orders.create(student, e.classId);
    }
}
