package com.hsbc.obs.interest.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyAccrualResponse(
        String accrualId,
        String accountId,
        LocalDate accrualDate,
        BigDecimal dayEndBalance,
        BigDecimal appliedRate,
        BigDecimal dailyFactor,
        BigDecimal accruedAmount,
        String interestType,
        String status) {
}
