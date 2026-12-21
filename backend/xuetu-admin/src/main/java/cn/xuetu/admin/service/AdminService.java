package cn.xuetu.admin.service;

import cn.xuetu.admin.dto.AdminLearning;
import cn.xuetu.admin.dto.AdminOrder;
import cn.xuetu.admin.dto.ClassInput;
import cn.xuetu.admin.dto.CourseInput;
import cn.xuetu.admin.dto.StudentView;
import cn.xuetu.auth.entity.Student;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.entity.Course;
import java.util.List;
import java.util.Map;

/** Business service contract. */
public interface AdminService {
    List<Student> learnerEntities();

    List<StudentView> learners();

    List<AdminOrder> orders();

    List<AdminLearning> learning();

    Map<String, Object> dashboard();

    Course saveCourse(Long id, CourseInput r);

    ClassView saveClass(Long id, ClassInput r);

    void deleteCourse(long id);

    void deleteClass(long id);
}
