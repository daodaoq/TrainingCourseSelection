package cn.xuetu.learning.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.learning.dto.LearningView;
import cn.xuetu.learning.entity.LearningRecord;
import cn.xuetu.learning.mapper.LearningMapper;
import cn.xuetu.learning.service.LearningService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LearningServiceImpl implements LearningService {
    private final LearningMapper records;
    private final CatalogService catalog;
    private final StudentMapper students;

    public LearningServiceImpl(
            LearningMapper records, CatalogService catalog, StudentMapper students) {
        this.records = records;
        this.catalog = catalog;
        this.students = students;
    }

    @Override
    public List<LearningView> list(long studentId) {
        return views(
                records.selectList(
                        new QueryWrapper<LearningRecord>()
                                .eq("student_id", studentId)
                                .orderByDesc("updated_at")));
    }

    @Override
    public Map<Long, LearningView> viewsByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return views(records.selectByIds(ids)).stream()
                .collect(Collectors.toMap(LearningView::id, Function.identity()));
    }

    private List<LearningView> views(List<LearningRecord> rows) {
        var classes = catalog.classViews(rows.stream().map(r -> r.classId).distinct().toList());
        return rows.stream().map(r -> view(r, classes.get(r.classId))).toList();
    }

    private LearningView view(LearningRecord r) {
        return view(r, catalog.classView(r.classId));
    }

    private LearningView view(LearningRecord r, ClassView c) {
        return new LearningView(
                r.id,
                r.orderId,
                r.classId,
                c.courseId(),
                c.courseTitle(),
                c.icon(),
                c.color(),
                c.name(),
                c.instructor(),
                c.startDate(),
                c.endDate(),
                r.progress,
                r.status,
                r.updatedAt);
    }

    private LearningRecord byOrder(long orderId) {
        return records.selectOne(new QueryWrapper<LearningRecord>().eq("order_id", orderId));
    }

    @Override
    public void createFor(long orderId, long studentId, long classId) {
        LearningRecord r = new LearningRecord();
        r.orderId = orderId;
        r.studentId = studentId;
        r.classId = classId;
        r.progress = 0;
        r.status = "ACTIVE";
        r.createdAt = LocalDateTime.now();
        r.updatedAt = r.createdAt;
        records.insert(r);
    }

    @Override
    public void transfer(long orderId, long targetClass) {
        var r = byOrder(orderId);
        if (r != null) {
            r.classId = targetClass;
            r.updatedAt = LocalDateTime.now();
            records.updateById(r);
        }
    }

    @Override
    public void close(long orderId) {
        var r = byOrder(orderId);
        if (r != null) {
            r.status = "CLOSED";
            r.updatedAt = LocalDateTime.now();
            records.updateById(r);
        }
    }

    @Transactional
    @Override
    public LearningView updateProgress(long studentId, long id, int progress) {
        students.lock(studentId);
        var r = records.selectById(id);
        if (r == null || r.studentId != studentId) {
            throw ApiException.missing("学习档案不存在");
        }
        if ("CLOSED".equals(r.status)) {
            throw ApiException.conflict("档案已关闭");
        }
        if (catalog.trainingClass(r.classId).startDate.isAfter(LocalDate.now())) {
            throw ApiException.conflict("班级尚未开课");
        }
        if (progress < r.progress || progress > 100) {
            throw ApiException.bad("学习进度不能倒退且必须在 0 到 100 之间");
        }
        r.progress = progress;
        r.status = progress == 100 ? "COMPLETED" : "ACTIVE";
        r.updatedAt = LocalDateTime.now();
        records.updateById(r);
        return view(r);
    }
}
