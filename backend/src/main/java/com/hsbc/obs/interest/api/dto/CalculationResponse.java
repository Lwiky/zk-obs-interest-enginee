package com.hsbc.obs.interest.api.dto;

import java.time.LocalDate;
import java.util.List;

public record CalculationResponse(
        String id,
        String accountId,
        LocalDate calculationDate,
        String resolvedSchemeId,
        String dayCountMethod,
        Integer daysInYear,
        Integer elapsedDays,
        String tierMethod,
        String calcMode,
        String appliedRate,
        String dailyRateFactor,
        String rawCalculatedAmount,
        String dailyAccrualStored,
        String displayAmount,
        String interestType,
        String reconciliationStatus,
        List<TierSliceDto> tierSlices,
        List<IntervalBreakdownDto> intervalBreakdowns,
        String routingCode,
        boolean duplicateReplay) {

    public record TierSliceDto(
            Integer tierIndex,
            String lowerBound,
            String upperBound,
            String balance,
            String annualRate,
            String dailyRateFactor,
            String accruedAmount) {
    }

    public record IntervalBreakdownDto(
            LocalDate startDate,
            LocalDate endDate,
            Integer days,
            String annualRate,
            String accruedAmount) {
    }
}
