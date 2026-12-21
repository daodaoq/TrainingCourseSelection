package cn.xuetu.catalog.service.impl;

import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.catalog.entity.TrainingClass;
import cn.xuetu.catalog.mapper.CourseMapper;
import cn.xuetu.catalog.mapper.TrainingClassMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class CatalogServiceImpl implements CatalogService {
    private final CourseMapper courses;
    private final TrainingClassMapper classes;

    public CatalogServiceImpl(CourseMapper courses, TrainingClassMapper classes) {
        this.courses = courses;
        this.classes = classes;
    }

    @Override
    public List<Course> search(String keyword, String category, String level) {
        var q = new QueryWrapper<Course>();
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.strip();
            q.and(
                    w ->
                            w.like("title", k)
                                    .or()
                                    .like("summary", k)
                                    .or()
                                    .like("category", k)
                                    .or()
                                    .like("audience", k));
        }
        if (category != null && !category.isBlank()) {
            q.eq("category", category);
        }
        if (level != null && !level.isBlank()) {
            q.eq("level", level);
        }
        return courses.selectList(q.orderByAsc("id"));
    }

    @Override
    public List<String> categories() {
        return search(null, null, null).stream().map(c -> c.category).distinct().toList();
    }

    @Override
    public Course course(long id) {
        var c = courses.selectById(id);
        if (c == null) {
            throw ApiException.missing("课程不存在");
        }
        return c;
    }

    @Override
    public TrainingClass trainingClass(long id) {
        var t = classes.selectById(id);
        if (t == null) {
            throw ApiException.missing("班级不存在");
        }
        return t;
    }

    @Override
    public ClassView classView(long id) {
        return view(trainingClass(id));
    }

    @Override
    public Map<Long, ClassView> classViews(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return views(classes.selectByIds(ids)).stream()
                .collect(Collectors.toMap(ClassView::id, Function.identity()));
    }

    private List<ClassView> views(List<TrainingClass> rows) {
        var courseIds = rows.stream().map(row -> row.courseId).distinct().toList();
        if (courseIds.isEmpty()) {
            return List.of();
        }
        var courseMap =
                courses.selectByIds(courseIds).stream()
                        .collect(Collectors.toMap(c -> c.id, Function.identity()));
        LocalDate today = LocalDate.now();
        return rows.stream().map(row -> view(row, courseMap.get(row.courseId), today)).toList();
    }

    @Override
    public List<ClassView> plans(Long courseId, String format, String status, String keyword) {
        var q = new QueryWrapper<TrainingClass>();
        if (courseId != null) {
            q.eq("course_id", courseId);
        }
        if (format != null && !format.isBlank()) {
            q.eq("format", format);
        }
        LocalDate today = LocalDate.now();
        if (status != null && !status.isBlank()) {
            switch (status) {
                case "ENDED" -> q.lt("end_date", today);
                case "STARTED" -> q.ge("end_date", today).le("start_date", today);
                case "FULL" ->
                        q.ge("end_date", today).gt("start_date", today).apply("taken >= capacity");
                case "OPEN" ->
                        q.ge("end_date", today).gt("start_date", today).apply("taken < capacity");
                default -> {
                    return List.of();
                }
            }
        }
        return views(classes.selectList(q.orderByAsc("start_date", "id"))).stream()
                .filter(
                        v ->
                                keyword == null
                                        || keyword.isBlank()
                                        || (v.name() + " " + v.courseTitle() + " " + v.instructor())
                                                .toLowerCase(Locale.ROOT)
                                                .contains(keyword.toLowerCase(Locale.ROOT)))
                .toList();
    }

    @Override
    public ClassView view(TrainingClass t) {
        return view(t, course(t.courseId), LocalDate.now());
    }

    private ClassView view(TrainingClass t, Course c, LocalDate today) {
        if (c == null) {
            throw ApiException.missing("课程不存在");
        }
        String status =
                t.endDate.isBefore(today)
                        ? "ENDED"
                        : !t.startDate.isAfter(today)
                                ? "STARTED"
                                : t.taken >= t.capacity ? "FULL" : "OPEN";
        return new ClassView(
                t.id,
                c.id,
                c.title,
                c.category,
                c.icon,
                c.color,
                c.price,
                t.name,
                t.instructor,
                t.location,
                t.format,
                t.schedule,
                t.startDate,
                t.endDate,
                t.capacity,
                t.taken,
                t.capacity - t.taken,
                status);
    }
}
