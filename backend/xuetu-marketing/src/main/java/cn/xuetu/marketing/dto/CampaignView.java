package cn.xuetu.marketing.dto;

import cn.xuetu.marketing.entity.CouponCampaign;

public record CampaignView(
        CouponCampaign campaign,
        String courseTitle,
        int remaining,
        boolean claimable,
        boolean alreadyClaimed) {}
