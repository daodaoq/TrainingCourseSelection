package cn.xuetu.resource.domain;

import cn.xuetu.auth.service.AuthService;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.instructor.service.InstructorService;
import cn.xuetu.learning.service.LearningService;
import cn.xuetu.resource.entity.CourseResource;
import cn.xuetu.teaching.service.TeachingService;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class ResourceScope {
    private final AuthService auth;
    private final CatalogService catalog;
    private final InstructorService instructors;
    private final LearningService learning;
    private final TeachingService teaching;

    public ResourceScope(
            AuthService auth,
            CatalogService catalog,
            InstructorService instructors,
            LearningService learning,
            TeachingService teaching) {
        this.auth = auth;
        this.catalog = catalog;
        this.instructors = instructors;
        this.learning = learning;
        this.teaching = teaching;
    }

    public record Scope(String role, Set<Long> courses, Set<Long> classes) {
        public boolean admin() {
            return "ADMIN".equals(role);
        }

        public boolean teacher() {
            return "TEACHER".equals(role);
        }

        public boolean student() {
            return "STUDENT".equals(role);
        }

        public boolean manages(CourseResource resource) {
            return admin()
                    || (teacher()
                            && resource.classId != null
                            && classes.contains(resource.classId));
        }

        public boolean reads(CourseResource resource) {
            if ("DELETING".equals(resource.state)) {
                return false;
            }
            if (manages(resource)) {
                return true;
            }
            return "PUBLISHED".equals(resource.state)
                    && (resource.classId != null
                            ? classes.contains(resource.classId)
                            : courses.contains(resource.courseId));
        }
    }

    public Scope current(long account) {
        String role = auth.role(account);
        if ("ADMIN".equals(role)) {
            return new Scope(role, Set.of(), Set.of());
        }
        if ("TEACHER".equals(role)) {
            List<ClassView> classes = instructors.myClasses(account);
            return new Scope(
                    role,
                    classes.stream().map(ClassView::courseId).collect(Collectors.toSet()),
                    classes.stream().map(ClassView::id).collect(Collectors.toSet()));
        }
        if ("STUDENT".equals(role)) {
            var records =
                    learning.list(account).stream()
                            .filter(r -> Set.of("ACTIVE", "COMPLETED").contains(r.status()))
                            .toList();
            return new Scope(
                    role,
                    records.stream().map(r -> r.courseId()).collect(Collectors.toSet()),
                    records.stream().map(r -> r.classId()).collect(Collectors.toSet()));
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "无课程资源访问权限");
    }

    public void validateScope(
            long account, long courseId, Long classId, Long lessonId, boolean lock) {
        Scope scope = current(account);
        if (scope.student() || (scope.teacher() && classId == null)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅教务可管理课程通用资料");
        }
        catalog.course(courseId);
        if (classId == null) {
            if (lessonId != null) {
                throw ApiException.bad("课时必须关联班级");
            }
            return;
        }
        if (scope.teacher()) {
            if (lock) {
                instructors.requireClassForUpdate(account, classId);
            } else {
                instructors.requireClass(account, classId);
            }
        }
        if (!catalog.trainingClass(classId).courseId.equals(courseId)) {
            throw ApiException.bad("班级与课程不一致");
        }
        if (lessonId != null && teaching.lessonClass(lessonId) != classId) {
            throw ApiException.bad("课时与班级不一致");
        }
    }
}
