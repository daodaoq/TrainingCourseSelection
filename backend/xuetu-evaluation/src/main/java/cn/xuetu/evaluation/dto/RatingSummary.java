package cn.xuetu.evaluation.dto;

import java.math.BigDecimal;
import java.util.Map;

public record RatingSummary(
        long count,
        BigDecimal overall,
        BigDecimal content,
        BigDecimal instructor,
        BigDecimal service,
        Map<Integer, Long> distribution) {}
