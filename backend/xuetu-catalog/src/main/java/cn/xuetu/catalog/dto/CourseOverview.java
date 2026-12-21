package cn.xuetu.catalog.dto;

import cn.xuetu.catalog.entity.Course;
import java.time.LocalDate;
import java.util.List;

public record CourseOverview(
        Course course,
        List<ClassView> classes,
        long availableClasses,
        int availableSeats,
        LocalDate nearestStartDate,
        List<Course> relatedCourses) {}
