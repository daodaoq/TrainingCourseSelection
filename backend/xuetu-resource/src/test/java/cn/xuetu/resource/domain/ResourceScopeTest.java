package cn.xuetu.resource.domain;

import static org.junit.jupiter.api.Assertions.*;

import cn.xuetu.resource.entity.CourseResource;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ResourceScopeTest {
    private CourseResource resource(Long classId, String state) {
        var resource = new CourseResource();
        resource.courseId = 5L;
        resource.classId = classId;
        resource.state = state;
        return resource;
    }

    @Test
    void paidLearnerOnlyReadsPublishedResourcesForTheirCourseOrClass() {
        var student = new ResourceScope.Scope("STUDENT", Set.of(5L), Set.of(12L));
        assertTrue(student.reads(resource(null, "PUBLISHED")));
        assertTrue(student.reads(resource(12L, "PUBLISHED")));
        assertFalse(student.reads(resource(13L, "PUBLISHED")));
        assertFalse(student.reads(resource(12L, "DRAFT")));
        assertFalse(student.reads(resource(12L, "WITHDRAWN")));
        assertFalse(student.manages(resource(12L, "PUBLISHED")));
    }

    @Test
    void teacherManagesAssignedClassButNotCourseWideOrOtherClassResources() {
        var teacher = new ResourceScope.Scope("TEACHER", Set.of(5L), Set.of(12L));
        assertTrue(teacher.reads(resource(12L, "DRAFT")));
        assertTrue(teacher.manages(resource(12L, "PUBLISHED")));
        assertTrue(teacher.reads(resource(null, "PUBLISHED")));
        assertFalse(teacher.manages(resource(null, "PUBLISHED")));
        assertFalse(teacher.reads(resource(null, "DRAFT")));
        assertFalse(teacher.reads(resource(13L, "PUBLISHED")));
        assertFalse(teacher.reads(resource(12L, "DELETING")));
    }
}
