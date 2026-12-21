package cn.xuetu.instructor.controller;

import cn.xuetu.instructor.dto.InstructorCreateRequest;
import cn.xuetu.instructor.dto.InstructorUpdateRequest;
import cn.xuetu.instructor.dto.InstructorView;
import cn.xuetu.instructor.service.InstructorService;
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
@RequestMapping("/api/admin/instructors")
public class AdminInstructorController {
    private final InstructorService instructors;

    public AdminInstructorController(InstructorService instructors) {
        this.instructors = instructors;
    }

    @GetMapping
    public List<InstructorView> list() {
        return instructors.list();
    }

    @PostMapping
    public ResponseEntity<InstructorView> create(
            @Valid @RequestBody InstructorCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(instructors.create(request));
    }

    @PutMapping("/{id}")
    public InstructorView update(
            @PathVariable long id, @Valid @RequestBody InstructorUpdateRequest request) {
        return instructors.update(id, request);
    }

    @PostMapping("/{id}/enable")
    public InstructorView enable(@PathVariable long id) {
        return instructors.setActive(id, true);
    }

    @PostMapping("/{id}/disable")
    public InstructorView disable(@PathVariable long id) {
        return instructors.setActive(id, false);
    }

    @PostMapping("/{id}/classes/{classId}")
    public InstructorView assign(@PathVariable long id, @PathVariable long classId) {
        return instructors.assign(id, classId);
    }

    @DeleteMapping("/classes/{classId}")
    public Map<String, Boolean> unassign(@PathVariable long classId) {
        instructors.unassign(classId);
        return Map.of("success", true);
    }
}
