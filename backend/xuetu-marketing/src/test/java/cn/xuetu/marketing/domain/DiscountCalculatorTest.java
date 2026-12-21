package cn.xuetu.marketing.domain;

import static org.junit.jupiter.api.Assertions.*;

import cn.xuetu.common.exception.ApiException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DiscountCalculatorTest {
    @Test
    void calculatesFixedAndPercentageDiscountWithCurrencyPrecision() {
        var fixed =
                DiscountCalculator.calculate(
                        new BigDecimal("1500.00"),
                        "FIXED",
                        new BigDecimal("200"),
                        new BigDecimal("1000"),
                        1L,
                        "满减");
        assertEquals(new BigDecimal("1300.00"), fixed.payableAmount());
        var percentage =
                DiscountCalculator.calculate(
                        new BigDecimal("99.99"),
                        "PERCENT",
                        new BigDecimal("12.50"),
                        BigDecimal.ZERO,
                        2L,
                        "折扣");
        assertEquals(new BigDecimal("12.50"), percentage.discountAmount());
        assertEquals(new BigDecimal("87.49"), percentage.payableAmount());
    }

    @Test
    void enforcesMinimumAndPreventsNegativePayableAmount() {
        assertThrows(
                ApiException.class,
                () ->
                        DiscountCalculator.calculate(
                                new BigDecimal("99"),
                                "FIXED",
                                new BigDecimal("20"),
                                new BigDecimal("100"),
                                1L,
                                "满减"));
        var quote =
                DiscountCalculator.calculate(
                        new BigDecimal("50.00"),
                        "FIXED",
                        new BigDecimal("100"),
                        BigDecimal.ZERO,
                        1L,
                        "满减");
        assertEquals(new BigDecimal("0.00"), quote.payableAmount());
    }
}
