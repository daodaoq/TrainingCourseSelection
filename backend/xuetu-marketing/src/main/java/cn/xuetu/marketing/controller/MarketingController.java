package cn.xuetu.marketing.controller;

import cn.xuetu.marketing.dto.CampaignView;
import cn.xuetu.marketing.dto.CouponView;
import cn.xuetu.marketing.service.MarketingService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/marketing")
public class MarketingController {
    private final MarketingService marketing;

    public MarketingController(MarketingService marketing) {
        this.marketing = marketing;
    }

    @GetMapping("/campaigns")
    public List<CampaignView> campaigns(@RequestAttribute("studentId") long student) {
        return marketing.campaigns(student);
    }

    @PostMapping("/campaigns/{id}/claim")
    public CouponView claim(@RequestAttribute("studentId") long student, @PathVariable long id) {
        return marketing.claim(student, id);
    }

    @GetMapping("/coupons")
    public List<CouponView> coupons(@RequestAttribute("studentId") long student) {
        return marketing.myCoupons(student);
    }

    @GetMapping("/coupons/eligible")
    public List<CouponView> eligible(
            @RequestAttribute("studentId") long student, @RequestParam long courseId) {
        return marketing.eligibleCoupons(student, courseId);
    }
}
