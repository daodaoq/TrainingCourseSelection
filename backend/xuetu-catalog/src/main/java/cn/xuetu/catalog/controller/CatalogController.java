package cn.xuetu.catalog.controller;

import cn.xuetu.catalog.application.CatalogFacade;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.dto.CourseBrowseQuery;
import cn.xuetu.catalog.dto.CourseOverview;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalog;
    private final CatalogFacade facade;

    public CatalogController(CatalogService catalog, CatalogFacade facade) {
        this.catalog = catalog;
        this.facade = facade;
    }

    @GetMapping("/courses")
    public List<Course> courses(
            @RequestParam(required = false) @Size(max = 100) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String level) {
        return catalog.search(keyword, category, level);
    }

    @GetMapping("/courses/page")
    public PageResult<Course> browse(
            @RequestParam(required = false) @Size(max = 100) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String level,
            @RequestParam(defaultValue = "default") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size) {
        return facade.browse(
                new CourseBrowseQuery(keyword, category, level, sort, new PageQuery(page, size)));
    }

    @GetMapping("/courses/categories")
    public List<String> categories() {
        return catalog.categories();
    }

    @GetMapping("/courses/{id}")
    public Course course(@PathVariable long id) {
        return catalog.course(id);
    }

    @GetMapping("/courses/{id}/overview")
    public CourseOverview overview(@PathVariable long id) {
        return facade.overview(id);
    }

    @GetMapping("/classes")
    public List<ClassView> classes(
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String format,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return catalog.plans(courseId, format, status, keyword);
    }

    @GetMapping("/classes/page")
    public PageResult<ClassView> classPage(
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String format,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size) {
        return facade.browseClasses(courseId, format, status, keyword, new PageQuery(page, size));
    }

    @GetMapping("/classes/{id}")
    public ClassView classDetail(@PathVariable long id) {
        return catalog.classView(id);
    }
}
