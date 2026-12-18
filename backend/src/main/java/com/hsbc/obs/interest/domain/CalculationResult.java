package com.hsbc.obs.interest.domain;

import java.math.BigDecimal;
import java.util.List;

public record CalculationResult(
        String resolvedSchemeId,
        DayOption dayCountMethod,
        int daysInYear,
        int elapsedDays,
        TierMethod tierMethod,
        CalcMode calcMode,
        BigDecimal appliedRate,
        BigDecimal dailyRateFactor,
        BigDecimal rawCalculatedAmount,
        BigDecimal dailyAccrualStored,
        BigDecimal displayAmount,
        InterestType interestType,
        ReconciliationStatus reconciliationStatus,
        List<TierSliceResult> tierSlices,
        List<IntervalBreakdown> intervalBreakdowns,
        String routingCode) {
}
