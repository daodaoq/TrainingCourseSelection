package cn.xuetu.marketing.domain;

import cn.xuetu.common.dto.PriceQuote;
import cn.xuetu.common.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public final class DiscountCalculator {
    private DiscountCalculator() {}

    public static PriceQuote calculate(
            BigDecimal base,
            String type,
            BigDecimal value,
            BigDecimal minimum,
            Long couponId,
            String title) {
        if (base.compareTo(minimum) < 0) {
            throw ApiException.conflict("订单金额未达到优惠券使用门槛");
        }
        BigDecimal discount =
                switch (type) {
                    case "FIXED" -> value;
                    case "PERCENT" ->
                            base.multiply(value)
                                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    default -> throw ApiException.bad("优惠类型无效");
                };
        discount = discount.min(base).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal payable = base.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        return new PriceQuote(
                base.setScale(2, RoundingMode.HALF_UP), discount, payable, couponId, title);
    }
}
