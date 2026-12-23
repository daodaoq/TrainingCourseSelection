package cn.xuetu.resource.dto;

import java.util.List;

public record ResourceOptions(List<CourseOption> courses, List<ClassOption> classes) {
    public record CourseOption(long id, String title) {}

    public record ClassOption(long id, long courseId, String name) {}

    public record LessonOption(long id, String title) {}
}
