package com.hsbc.obs.interest.domain;

import java.math.BigDecimal;

public record TierSliceResult(
        int tierIndex,
        BigDecimal lowerBound,
        BigDecimal upperBound,
        BigDecimal balance,
        BigDecimal annualRate,
        BigDecimal dailyRateFactor,
        BigDecimal accruedAmount) {
}
