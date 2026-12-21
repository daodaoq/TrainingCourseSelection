package cn.xuetu.search.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.search.dto.OrderActivityPage;
import cn.xuetu.search.service.SearchEngineService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SearchController {
    private final SearchEngineService search;

    public SearchController(SearchEngineService search) {
        this.search = search;
    }

    @GetMapping("/api/admin/search/status")
    public Map<String, Object> status() {
        return search.status();
    }

    @PostMapping("/api/admin/search/rebuild")
    public Map<String, Boolean> rebuild() {
        search.rebuildAll();
        return Map.of("success", true);
    }

    @GetMapping("/api/admin/search/order-events")
    public OrderActivityPage allEvents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return search.activity(null, keyword, type, new PageQuery(page, size));
    }

    @GetMapping("/api/search/order-events")
    public OrderActivityPage myEvents(
            @RequestAttribute("studentId") long student,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return search.activity(student, keyword, type, new PageQuery(page, size));
    }
}
