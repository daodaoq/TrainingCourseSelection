package cn.xuetu.common.contract;

import cn.xuetu.common.dto.PriceQuote;
import java.math.BigDecimal;
import java.util.Map;

/** Coupon state transitions participate in the enrollment transaction. */
public interface CouponPolicy {
    PriceQuote quote(long studentId, long courseId, BigDecimal basePrice, Long couponId);

    PriceQuote reserve(long studentId, long courseId, BigDecimal basePrice, Long couponId);

    void bindOrder(long orderId, PriceQuote quote);

    void paid(long orderId);

    void release(long orderId);

    PriceQuote orderPrice(long orderId, BigDecimal paidAmount);

    Map<Long, PriceQuote> orderPrices(Map<Long, BigDecimal> amounts);
}
