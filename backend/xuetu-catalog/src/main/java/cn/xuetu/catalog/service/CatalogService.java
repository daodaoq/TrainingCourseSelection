package cn.xuetu.catalog.service;

import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.catalog.entity.TrainingClass;
import java.util.List;

/** Business service contract. */
public interface CatalogService {
    List<Course> search(String keyword, String category, String level);

    List<String> categories();

    Course course(long id);

    TrainingClass trainingClass(long id);

    ClassView classView(long id);

    List<ClassView> plans(Long courseId, String format, String status, String keyword);

    ClassView view(TrainingClass t);
}
