package cn.xuetu.auth.dto;

import cn.xuetu.auth.entity.Student;

public record StudentProfile(
        Long id,
        String username,
        String displayName,
        String phone,
        String email,
        String role,
        String avatarUrl) {

    public static StudentProfile from(Student student, String role) {
        String avatarUrl =
                student.avatarVersion == null
                        ? null
                        : "/api/account/avatar/" + student.avatarVersion;
        return new StudentProfile(
                student.id,
                student.username,
                student.displayName,
                student.phone,
                student.email,
                role,
                avatarUrl);
    }
}
