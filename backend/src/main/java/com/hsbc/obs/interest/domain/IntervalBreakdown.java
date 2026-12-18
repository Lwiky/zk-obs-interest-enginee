package com.hsbc.obs.interest.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record IntervalBreakdown(
        LocalDate startDate,
        LocalDate endDate,
        int days,
        BigDecimal annualRate,
        BigDecimal accruedAmount) {
}
