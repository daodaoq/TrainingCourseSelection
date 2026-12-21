package cn.xuetu.catalog.application;

import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.dto.CourseBrowseQuery;
import cn.xuetu.catalog.dto.CourseOverview;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;

public interface CatalogFacade {
    PageResult<Course> browse(CourseBrowseQuery query);

    PageResult<ClassView> browseClasses(
            Long courseId, String format, String status, String keyword, PageQuery pagination);

    CourseOverview overview(long courseId);
}
