package com.hsbc.obs.interest.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record SchemeDefinition(
        String schemeId,
        CalcMode calcMode,
        TierMethod tierMethod,
        DayOption dayOption,
        String baseRateCode,
        BigDecimal fixedRate,
        BigDecimal marginMultiplier,
        BigDecimal marginAdditive,
        List<TierDefinition> tiers) {

    public SchemeDefinition {
        Objects.requireNonNull(schemeId, "schemeId");
        Objects.requireNonNull(calcMode, "calcMode");
        Objects.requireNonNull(tierMethod, "tierMethod");
        Objects.requireNonNull(dayOption, "dayOption");
        Objects.requireNonNull(tiers, "tiers");
        marginMultiplier = marginMultiplier == null ? BigDecimal.ONE : marginMultiplier;
        marginAdditive = marginAdditive == null ? BigDecimal.ZERO : marginAdditive;
        tiers = List.copyOf(tiers);
    }

    public static SchemeDefinition simple(
            String schemeId,
            TierMethod tierMethod,
            DayOption dayOption,
            List<TierDefinition> tiers) {
        return new SchemeDefinition(
                schemeId,
                CalcMode.SIMPLE,
                tierMethod,
                dayOption,
                "FIXED",
                null,
                BigDecimal.ONE,
                BigDecimal.ZERO,
                tiers);
    }

    public static SchemeDefinition compound(
            String schemeId,
            TierMethod tierMethod,
            DayOption dayOption,
            List<TierDefinition> tiers) {
        return new SchemeDefinition(
                schemeId,
                CalcMode.COMPOUND,
                tierMethod,
                dayOption,
                "FIXED",
                null,
                BigDecimal.ONE,
                BigDecimal.ZERO,
                tiers);
    }
}
