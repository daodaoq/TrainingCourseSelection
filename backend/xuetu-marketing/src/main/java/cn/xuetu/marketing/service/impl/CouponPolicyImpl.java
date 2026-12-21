package cn.xuetu.marketing.service.impl;

import cn.xuetu.common.contract.CouponPolicy;
import cn.xuetu.common.dto.PriceQuote;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.marketing.domain.DiscountCalculator;
import cn.xuetu.marketing.entity.OrderDiscount;
import cn.xuetu.marketing.entity.StudentCoupon;
import cn.xuetu.marketing.mapper.OrderDiscountMapper;
import cn.xuetu.marketing.mapper.StudentCouponMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class CouponPolicyImpl implements CouponPolicy {
    private final StudentCouponMapper coupons;
    private final OrderDiscountMapper discounts;

    public CouponPolicyImpl(StudentCouponMapper coupons, OrderDiscountMapper discounts) {
        this.coupons = coupons;
        this.discounts = discounts;
    }

    @Override
    public PriceQuote quote(long studentId, long courseId, BigDecimal basePrice, Long couponId) {
        if (couponId == null) {
            return PriceQuote.standard(basePrice);
        }
        return validate(coupons.selectById(couponId), studentId, courseId, basePrice);
    }

    @Override
    public PriceQuote reserve(long studentId, long courseId, BigDecimal basePrice, Long couponId) {
        if (couponId == null) {
            return PriceQuote.standard(basePrice);
        }
        StudentCoupon coupon = coupons.lock(couponId);
        PriceQuote quote = validate(coupon, studentId, courseId, basePrice);
        coupon.status = "RESERVED";
        coupons.updateById(coupon);
        return quote;
    }

    @Override
    public void bindOrder(long orderId, PriceQuote quote) {
        if (quote.couponId() == null) {
            return;
        }
        StudentCoupon coupon = coupons.lock(quote.couponId());
        if (coupon == null || !"RESERVED".equals(coupon.status) || coupon.orderId != null) {
            throw ApiException.conflict("优惠券占用记录已变化");
        }
        coupon.orderId = orderId;
        coupons.updateById(coupon);
        OrderDiscount discount = new OrderDiscount();
        discount.orderId = orderId;
        discount.studentCouponId = coupon.id;
        discount.originalAmount = quote.originalAmount();
        discount.discountAmount = quote.discountAmount();
        discount.payableAmount = quote.payableAmount();
        discount.createdAt = LocalDateTime.now();
        discounts.insert(discount);
    }

    @Override
    public void paid(long orderId) {
        var discount = findDiscount(orderId);
        if (discount == null) {
            return;
        }
        var coupon = coupons.lock(discount.studentCouponId);
        if (coupon == null
                || !Long.valueOf(orderId).equals(coupon.orderId)
                || !"RESERVED".equals(coupon.status)) {
            throw ApiException.conflict("优惠券状态异常，无法完成缴费");
        }
        coupon.status = "USED";
        coupons.updateById(coupon);
    }

    @Override
    public void release(long orderId) {
        var discount = findDiscount(orderId);
        if (discount == null) {
            return;
        }
        var coupon = coupons.lock(discount.studentCouponId);
        if (coupon == null || !Long.valueOf(orderId).equals(coupon.orderId)) {
            return;
        }
        String status = coupon.expiresAt.isAfter(LocalDateTime.now()) ? "AVAILABLE" : "EXPIRED";
        coupons.update(
                null,
                new UpdateWrapper<StudentCoupon>()
                        .eq("id", coupon.id)
                        .set("status", status)
                        .set("order_id", null));
    }

    @Override
    public PriceQuote orderPrice(long orderId, BigDecimal paidAmount) {
        var discount = findDiscount(orderId);
        if (discount == null) {
            return PriceQuote.standard(paidAmount);
        }
        var coupon = coupons.selectById(discount.studentCouponId);
        return new PriceQuote(
                discount.originalAmount,
                discount.discountAmount,
                discount.payableAmount,
                discount.studentCouponId,
                coupon == null ? "优惠券" : coupon.title);
    }

    @Override
    public Map<Long, PriceQuote> orderPrices(Map<Long, BigDecimal> amounts) {
        if (amounts.isEmpty()) {
            return Map.of();
        }
        var rows =
                discounts.selectList(
                        new QueryWrapper<OrderDiscount>().in("order_id", amounts.keySet()));
        Map<Long, PriceQuote> result = new HashMap<>();
        amounts.forEach((id, amount) -> result.put(id, PriceQuote.standard(amount)));
        if (rows.isEmpty()) {
            return result;
        }
        var couponIds = rows.stream().map(row -> row.studentCouponId).distinct().toList();
        var byId =
                coupons.selectByIds(couponIds).stream()
                        .collect(Collectors.toMap(coupon -> coupon.id, Function.identity()));
        for (OrderDiscount discount : rows) {
            var coupon = byId.get(discount.studentCouponId);
            result.put(
                    discount.orderId,
                    new PriceQuote(
                            discount.originalAmount,
                            discount.discountAmount,
                            discount.payableAmount,
                            discount.studentCouponId,
                            coupon == null ? "优惠券" : coupon.title));
        }
        return result;
    }

    private PriceQuote validate(StudentCoupon coupon, long student, long course, BigDecimal base) {
        if (coupon == null || coupon.studentId != student) {
            throw ApiException.missing("优惠券不存在");
        }
        if (!"AVAILABLE".equals(coupon.status) || !coupon.expiresAt.isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("优惠券当前不可使用");
        }
        if (coupon.courseId != null && coupon.courseId != course) {
            throw ApiException.bad("优惠券不适用于该课程");
        }
        return DiscountCalculator.calculate(
                base,
                coupon.discountType,
                coupon.discountValue,
                coupon.minSpend,
                coupon.id,
                coupon.title);
    }

    private OrderDiscount findDiscount(long orderId) {
        return discounts.selectOne(new QueryWrapper<OrderDiscount>().eq("order_id", orderId));
    }
}
