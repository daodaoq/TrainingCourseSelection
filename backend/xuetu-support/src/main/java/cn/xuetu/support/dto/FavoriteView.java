package cn.xuetu.support.dto;

import cn.xuetu.catalog.entity.Course;
import java.time.LocalDateTime;

public record FavoriteView(Long id, Course course, LocalDateTime createdAt) {}
