package cn.xuetu.catalog.service;

import cn.xuetu.catalog.dto.CourseBrowseQuery;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.common.dto.PageResult;
import java.util.Optional;

/** Optional search read model; the catalog remains the authoritative business store. */
public interface CourseSearchGateway {
    Optional<PageResult<Course>> browse(CourseBrowseQuery query);
}
