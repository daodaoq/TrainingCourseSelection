package cn.xuetu.enrollment.dto;

import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.common.dto.PriceQuote;
import java.math.BigDecimal;

public record CheckoutPreview(
        ClassView trainingClass,
        EnrollmentEligibility eligibility,
        BigDecimal amount,
        PriceQuote pricing,
        int paymentDeadlineHours,
        String refundPolicy) {}
