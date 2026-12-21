package cn.xuetu.evaluation.dto;

import java.math.BigDecimal;

/** Internal database aggregate; histogram is converted to the public rating summary. */
public record RatingAggregate(
        long reviewCount,
        BigDecimal overall,
        BigDecimal content,
        BigDecimal instructor,
        BigDecimal service,
        long stars1,
        long stars2,
        long stars3,
        long stars4,
        long stars5) {}
