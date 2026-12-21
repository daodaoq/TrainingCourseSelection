package cn.xuetu.teaching.dto;

import cn.xuetu.teaching.entity.Lesson;
import java.time.LocalDateTime;

public record LessonView(
        Lesson lesson, boolean completed, boolean canCheckIn, LocalDateTime completedAt) {}
