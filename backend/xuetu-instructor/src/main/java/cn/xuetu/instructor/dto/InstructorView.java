package cn.xuetu.instructor.dto;

import cn.xuetu.catalog.dto.ClassView;
import java.util.List;

public record InstructorView(
        Long id,
        Long accountId,
        String username,
        String displayName,
        String specialty,
        String bio,
        String email,
        String phone,
        String status,
        List<ClassView> classes) {}
