package cn.xuetu.catalog.application.impl;

import cn.xuetu.catalog.application.CatalogFacade;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.dto.CourseBrowseQuery;
import cn.xuetu.catalog.dto.CourseOverview;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.catalog.service.CourseSearchGateway;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import java.util.Comparator;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class CatalogFacadeImpl implements CatalogFacade {
    private final CatalogService catalog;
    private final Optional<CourseSearchGateway> search;

    public CatalogFacadeImpl(CatalogService catalog, Optional<CourseSearchGateway> search) {
        this.catalog = catalog;
        this.search = search;
    }

    @Override
    public PageResult<Course> browse(CourseBrowseQuery query) {
        String sort = query.sort() == null ? "default" : query.sort();
        Comparator<Course> comparator =
                switch (sort) {
                    case "default" -> Comparator.comparing(c -> c.id);
                    case "price_asc" -> Comparator.comparing(c -> c.price);
                    case "price_desc" -> Comparator.comparing((Course c) -> c.price).reversed();
                    case "hours_desc" -> Comparator.comparing((Course c) -> c.hours).reversed();
                    default -> throw ApiException.bad("课程排序方式无效");
                };
        var indexed = search.flatMap(gateway -> gateway.browse(query));
        if (indexed.isPresent()) {
            return indexed.get();
        }
        var courses = catalog.search(query.keyword(), query.category(), query.level());
        return PageResult.slice(
                courses.stream().sorted(comparator.thenComparing(c -> c.id)).toList(),
                query.pagination());
    }

    @Override
    public PageResult<ClassView> browseClasses(
            Long courseId, String format, String status, String keyword, PageQuery pagination) {
        return PageResult.slice(catalog.plans(courseId, format, status, keyword), pagination);
    }

    @Override
    public CourseOverview overview(long courseId) {
        var course = catalog.course(courseId);
        var classes = catalog.plans(courseId, null, null, null);
        var open = classes.stream().filter(c -> "OPEN".equals(c.status())).toList();
        var related =
                catalog.search(null, course.category, null).stream()
                        .filter(c -> !c.id.equals(course.id))
                        .limit(4)
                        .toList();
        return new CourseOverview(
                course,
                classes,
                open.size(),
                open.stream().mapToInt(ClassView::remaining).sum(),
                open.stream().map(ClassView::startDate).min(Comparator.naturalOrder()).orElse(null),
                related);
    }
}
