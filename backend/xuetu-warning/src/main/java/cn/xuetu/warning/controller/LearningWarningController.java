package cn.xuetu.warning.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.warning.entity.LearningWarning;
import cn.xuetu.warning.service.LearningWarningService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/warnings", "/api/admin/warnings", "/api/teacher/warnings"})
public class LearningWarningController {
    private final LearningWarningService service;

    public LearningWarningController(LearningWarningService service) {
        this.service = service;
    }

    @GetMapping
    public PageResult<LearningWarning> list(
            @RequestAttribute("studentId") long account,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(account, status, new PageQuery(page, size));
    }

    public record FollowUp(String note) {}

    @PostMapping("/{id}/follow-up")
    public LearningWarning followUp(
            @RequestAttribute("studentId") long account,
            @PathVariable long id,
            @RequestBody FollowUp input) {
        return service.followUp(account, id, input.note());
    }

    @PostMapping("/scan")
    public Map<String, Integer> scan(@RequestAttribute("studentId") long account) {
        return service.scanAsAdmin(account);
    }
}
