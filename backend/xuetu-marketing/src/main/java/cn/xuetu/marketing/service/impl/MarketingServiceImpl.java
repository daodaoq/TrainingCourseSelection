package cn.xuetu.marketing.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.marketing.dto.CampaignRequest;
import cn.xuetu.marketing.dto.CampaignView;
import cn.xuetu.marketing.dto.CouponView;
import cn.xuetu.marketing.entity.CouponCampaign;
import cn.xuetu.marketing.entity.StudentCoupon;
import cn.xuetu.marketing.mapper.CouponCampaignMapper;
import cn.xuetu.marketing.mapper.StudentCouponMapper;
import cn.xuetu.marketing.service.MarketingService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarketingServiceImpl implements MarketingService {
    private final CouponCampaignMapper campaigns;
    private final StudentCouponMapper coupons;
    private final StudentMapper students;
    private final CatalogService catalog;
    private final NotificationPublisher notifications;

    public MarketingServiceImpl(
            CouponCampaignMapper campaigns,
            StudentCouponMapper coupons,
            StudentMapper students,
            CatalogService catalog,
            NotificationPublisher notifications) {
        this.campaigns = campaigns;
        this.coupons = coupons;
        this.students = students;
        this.catalog = catalog;
        this.notifications = notifications;
    }

    @Override
    public List<CampaignView> campaigns(long studentId) {
        return campaigns
                .selectList(
                        new QueryWrapper<CouponCampaign>()
                                .eq("status", "ACTIVE")
                                .orderByAsc("end_at"))
                .stream()
                .map(c -> view(c, studentId))
                .toList();
    }

    @Override
    public List<CouponView> myCoupons(long studentId) {
        return coupons
                .selectList(
                        new QueryWrapper<StudentCoupon>()
                                .eq("student_id", studentId)
                                .orderByDesc("claimed_at"))
                .stream()
                .map(this::view)
                .toList();
    }

    @Override
    public List<CouponView> eligibleCoupons(long studentId, long courseId) {
        var course = catalog.course(courseId);
        return myCoupons(studentId).stream()
                .filter(
                        c ->
                                "AVAILABLE".equals(c.status())
                                        && (c.courseId() == null || c.courseId() == courseId)
                                        && course.price.compareTo(c.minSpend()) >= 0)
                .toList();
    }

    @Override
    @Transactional
    public CouponView claim(long studentId, long campaignId) {
        students.lock(studentId);
        CouponCampaign campaign = campaigns.lock(campaignId);
        if (campaign == null) {
            throw ApiException.missing("优惠活动不存在");
        }
        StudentCoupon existing =
                coupons.selectOne(
                        new QueryWrapper<StudentCoupon>()
                                .eq("student_id", studentId)
                                .eq("campaign_id", campaignId));
        if (existing != null) {
            return view(existing);
        }
        if (!claimable(campaign)) {
            throw ApiException.conflict("优惠活动未开放、已结束或券已领完");
        }
        StudentCoupon coupon = new StudentCoupon();
        coupon.studentId = studentId;
        coupon.campaignId = campaign.id;
        coupon.title = campaign.title;
        coupon.discountType = campaign.discountType;
        coupon.discountValue = campaign.discountValue;
        coupon.minSpend = campaign.minSpend;
        coupon.courseId = campaign.courseId;
        coupon.status = "AVAILABLE";
        coupon.claimedAt = LocalDateTime.now();
        coupon.expiresAt = campaign.endAt;
        coupons.insert(coupon);
        campaign.claimedCount++;
        campaign.updatedAt = LocalDateTime.now();
        campaigns.updateById(campaign);
        notifications.publish(
                studentId, "COUPON", "优惠券领取成功", coupon.title + " 已放入个人券包", "/coupons");
        return view(coupon);
    }

    @Override
    public List<CampaignView> adminCampaigns() {
        return campaigns
                .selectList(new QueryWrapper<CouponCampaign>().orderByDesc("created_at", "id"))
                .stream()
                .map(c -> view(c, null))
                .toList();
    }

    @Override
    @Transactional
    public CampaignView save(Long id, CampaignRequest request) {
        if (!List.of("FIXED", "PERCENT").contains(request.discountType())
                || ("PERCENT".equals(request.discountType())
                        && request.discountValue().compareTo(BigDecimal.valueOf(100)) > 0)
                || !request.endAt().isAfter(request.startAt())) {
            throw ApiException.bad("优惠规则或活动时间无效");
        }
        if (request.courseId() != null) {
            catalog.course(request.courseId());
        }
        CouponCampaign campaign = id == null ? new CouponCampaign() : campaigns.lock(id);
        if (campaign == null) {
            throw ApiException.missing("优惠活动不存在");
        }
        if (id != null && request.totalStock() < campaign.claimedCount) {
            throw ApiException.conflict("库存不可低于已领取数量");
        }
        campaign.title = request.title();
        campaign.description = request.description();
        campaign.discountType = request.discountType();
        campaign.discountValue = request.discountValue();
        campaign.minSpend = request.minSpend();
        campaign.courseId = request.courseId();
        campaign.totalStock = request.totalStock();
        campaign.startAt = request.startAt();
        campaign.endAt = request.endAt();
        campaign.updatedAt = LocalDateTime.now();
        if (id == null) {
            campaign.status = "DRAFT";
            campaign.claimedCount = 0;
            campaign.createdAt = campaign.updatedAt;
            campaigns.insert(campaign);
        } else {
            campaigns.updateById(campaign);
            campaigns.update(
                    null,
                    new UpdateWrapper<CouponCampaign>()
                            .eq("id", id)
                            .set("course_id", request.courseId()));
        }
        return view(campaign, null);
    }

    @Override
    @Transactional
    public CampaignView changeStatus(long id, String status) {
        if (!List.of("ACTIVE", "PAUSED").contains(status)) {
            throw ApiException.bad("活动状态无效");
        }
        CouponCampaign campaign = campaigns.lock(id);
        if (campaign == null) {
            throw ApiException.missing("优惠活动不存在");
        }
        if ("ACTIVE".equals(status) && !campaign.endAt.isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("活动已过结束日期");
        }
        campaign.status = status;
        campaign.updatedAt = LocalDateTime.now();
        campaigns.updateById(campaign);
        return view(campaign, null);
    }

    private boolean claimable(CouponCampaign c) {
        LocalDateTime now = LocalDateTime.now();
        return "ACTIVE".equals(c.status)
                && !c.startAt.isAfter(now)
                && c.endAt.isAfter(now)
                && c.claimedCount < c.totalStock;
    }

    private CampaignView view(CouponCampaign campaign, Long student) {
        boolean claimed =
                student != null
                        && coupons.selectCount(
                                        new QueryWrapper<StudentCoupon>()
                                                .eq("student_id", student)
                                                .eq("campaign_id", campaign.id))
                                > 0;
        String course =
                campaign.courseId == null ? "全部课程" : catalog.course(campaign.courseId).title;
        return new CampaignView(
                campaign,
                course,
                campaign.totalStock - campaign.claimedCount,
                claimable(campaign) && !claimed,
                claimed);
    }

    private CouponView view(StudentCoupon coupon) {
        String status =
                "AVAILABLE".equals(coupon.status) && !coupon.expiresAt.isAfter(LocalDateTime.now())
                        ? "EXPIRED"
                        : coupon.status;
        return new CouponView(
                coupon.id,
                coupon.campaignId,
                coupon.title,
                coupon.discountType,
                coupon.discountValue,
                coupon.minSpend,
                coupon.courseId,
                coupon.courseId == null ? "全部课程" : catalog.course(coupon.courseId).title,
                status,
                coupon.orderId,
                coupon.claimedAt,
                coupon.expiresAt);
    }
}
