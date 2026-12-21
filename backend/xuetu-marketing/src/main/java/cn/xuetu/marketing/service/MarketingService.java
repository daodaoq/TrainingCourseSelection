package cn.xuetu.marketing.service;

import cn.xuetu.marketing.dto.CampaignRequest;
import cn.xuetu.marketing.dto.CampaignView;
import cn.xuetu.marketing.dto.CouponView;
import java.util.List;

public interface MarketingService {
    List<CampaignView> campaigns(long studentId);

    List<CouponView> myCoupons(long studentId);

    List<CouponView> eligibleCoupons(long studentId, long courseId);

    CouponView claim(long studentId, long campaignId);

    List<CampaignView> adminCampaigns();

    CampaignView save(Long id, CampaignRequest request);

    CampaignView changeStatus(long id, String status);
}
