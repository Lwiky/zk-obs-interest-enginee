package com.hsbc.obs.interest.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record TierDefinition(
        int tierIndex,
        BigDecimal trbLower,
        BigDecimal trbUpper,
        BigDecimal balanceLower,
        BigDecimal balanceUpper,
        BigDecimal baseRate,
        BigDecimal marginMultiplier,
        BigDecimal marginAdditive,
        BigDecimal pctVariance,
        BigDecimal spread,
        BigDecimal bonusSpread,
        BigDecimal minRate,
        BigDecimal maxRate) {

    public TierDefinition {
        Objects.requireNonNull(trbLower, "trbLower");
        Objects.requireNonNull(trbUpper, "trbUpper");
        Objects.requireNonNull(balanceLower, "balanceLower");
        Objects.requireNonNull(balanceUpper, "balanceUpper");
        Objects.requireNonNull(baseRate, "baseRate");
        marginMultiplier = marginMultiplier == null ? BigDecimal.ONE : marginMultiplier;
        marginAdditive = marginAdditive == null ? BigDecimal.ZERO : marginAdditive;
        pctVariance = pctVariance == null ? BigDecimal.ZERO : pctVariance;
        spread = spread == null ? BigDecimal.ZERO : spread;
        bonusSpread = bonusSpread == null ? BigDecimal.ZERO : bonusSpread;
    }

    public static TierDefinition rateBand(
            int tierIndex,
            BigDecimal trbLower,
            BigDecimal trbUpper,
            BigDecimal balanceLower,
            BigDecimal balanceUpper,
            BigDecimal baseRate) {
        return new TierDefinition(
                tierIndex,
                trbLower,
                trbUpper,
                balanceLower,
                balanceUpper,
                baseRate,
                BigDecimal.ONE,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                null,
                null);
    }

    public TierDefinition withRate(BigDecimal rate) {
        return new TierDefinition(
                tierIndex,
                trbLower,
                trbUpper,
                balanceLower,
                balanceUpper,
                rate,
                marginMultiplier,
                marginAdditive,
                pctVariance,
                spread,
                bonusSpread,
                minRate,
                maxRate);
    }
}
