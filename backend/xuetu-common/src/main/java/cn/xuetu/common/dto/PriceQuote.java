package cn.xuetu.common.dto;

import java.math.BigDecimal;

public record PriceQuote(
        BigDecimal originalAmount,
        BigDecimal discountAmount,
        BigDecimal payableAmount,
        Long couponId,
        String description) {
    public static PriceQuote standard(BigDecimal amount) {
        return new PriceQuote(amount, BigDecimal.ZERO.setScale(2), amount, null, "原价报名");
    }
}
