package cn.xuetu.planning.controller;

import cn.xuetu.planning.dto.PlanInput;
import cn.xuetu.planning.dto.PlanView;
import cn.xuetu.planning.service.StudyPlanService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/study-plans")
public class StudyPlanController {
    private final StudyPlanService service;

    public StudyPlanController(StudyPlanService service) {
        this.service = service;
    }

    @GetMapping
    public PlanView latest(@RequestAttribute("studentId") long account) {
        return service.latest(account);
    }

    @PostMapping
    public PlanView generate(
            @RequestAttribute("studentId") long account, @Valid @RequestBody PlanInput input) {
        return service.generate(account, input);
    }

    public record Completion(boolean completed) {}

    @PostMapping("/items/{id}/complete")
    public PlanView complete(
            @RequestAttribute("studentId") long account,
            @PathVariable long id,
            @RequestBody Completion input) {
        return service.complete(account, id, input.completed());
    }
}
