package cn.xuetu.portal.dto;

import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.learning.dto.LearningView;
import cn.xuetu.support.entity.Notification;
import java.util.List;

public record StudentDashboard(
        long totalCourses,
        long openClasses,
        long pendingOrders,
        long activeLearning,
        long unreadNotifications,
        long favoriteCourses,
        List<Course> courses,
        List<ClassView> upcoming,
        List<LearningView> learning,
        List<Notification> recentNotifications) {}
