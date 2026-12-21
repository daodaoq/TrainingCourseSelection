package cn.xuetu.admin.controller;

import cn.xuetu.admin.dto.ClassInput;
import cn.xuetu.admin.dto.CourseInput;
import cn.xuetu.admin.service.AdminService;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.entity.Course;
import cn.xuetu.catalog.service.CatalogService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminCatalogController {
    private final AdminService admin;
    private final CatalogService catalog;

    public AdminCatalogController(AdminService admin, CatalogService catalog) {
        this.admin = admin;
        this.catalog = catalog;
    }

    @GetMapping("/courses")
    public List<Course> courses() {
        return catalog.search(null, null, null);
    }

    @PostMapping("/courses")
    public ResponseEntity<Course> createCourse(@Valid @RequestBody CourseInput input) {
        return ResponseEntity.status(HttpStatus.CREATED).body(admin.saveCourse(null, input));
    }

    @PutMapping("/courses/{id}")
    public Course updateCourse(@PathVariable long id, @Valid @RequestBody CourseInput input) {
        return admin.saveCourse(id, input);
    }

    @DeleteMapping("/courses/{id}")
    public Map<String, Boolean> deleteCourse(@PathVariable long id) {
        admin.deleteCourse(id);
        return Map.of("success", true);
    }

    @GetMapping("/classes")
    public List<ClassView> classes() {
        return catalog.plans(null, null, null, null);
    }

    @PostMapping("/classes")
    public ResponseEntity<ClassView> createClass(@Valid @RequestBody ClassInput input) {
        return ResponseEntity.status(HttpStatus.CREATED).body(admin.saveClass(null, input));
    }

    @PutMapping("/classes/{id}")
    public ClassView updateClass(@PathVariable long id, @Valid @RequestBody ClassInput input) {
        return admin.saveClass(id, input);
    }

    @DeleteMapping("/classes/{id}")
    public Map<String, Boolean> deleteClass(@PathVariable long id) {
        admin.deleteClass(id);
        return Map.of("success", true);
    }
}
