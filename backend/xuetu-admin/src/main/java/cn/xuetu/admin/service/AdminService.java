package cn.xuetu.admin.service;

import cn.xuetu.admin.dto.ClassInput;
import cn.xuetu.admin.dto.CourseInput;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.entity.Course;
import java.util.Map;

/** Business service contract. */
public interface AdminService {
    Map<String, Object> dashboard();

    Course saveCourse(Long id, CourseInput r);

    ClassView saveClass(Long id, ClassInput r);

    void deleteCourse(long id);

    void deleteClass(long id);
}
