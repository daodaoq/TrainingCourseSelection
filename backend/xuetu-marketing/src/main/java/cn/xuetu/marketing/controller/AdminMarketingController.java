package cn.xuetu.marketing.controller;

import cn.xuetu.marketing.dto.CampaignRequest;
import cn.xuetu.marketing.dto.CampaignView;
import cn.xuetu.marketing.service.MarketingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/marketing/campaigns")
public class AdminMarketingController {
    private final MarketingService marketing;

    public AdminMarketingController(MarketingService marketing) {
        this.marketing = marketing;
    }

    @GetMapping
    public List<CampaignView> campaigns() {
        return marketing.adminCampaigns();
    }

    @PostMapping
    public ResponseEntity<CampaignView> create(@Valid @RequestBody CampaignRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(marketing.save(null, request));
    }

    @PutMapping("/{id}")
    public CampaignView update(@PathVariable long id, @Valid @RequestBody CampaignRequest request) {
        return marketing.save(id, request);
    }

    @PostMapping("/{id}/activate")
    public CampaignView activate(@PathVariable long id) {
        return marketing.changeStatus(id, "ACTIVE");
    }

    @PostMapping("/{id}/pause")
    public CampaignView pause(@PathVariable long id) {
        return marketing.changeStatus(id, "PAUSED");
    }
}
