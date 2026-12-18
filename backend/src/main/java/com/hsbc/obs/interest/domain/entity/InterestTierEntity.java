package com.hsbc.obs.interest.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "INTEREST_TIER_MATRIX")
public class InterestTierEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "TIER_ID")
    private UUID tierId;

    @Column(name = "SCHEME_ID", nullable = false, length = 20)
    private String schemeId;

    @Column(name = "VERSION_NO", nullable = false)
    private Integer versionNo;

    @Column(name = "TIER_INDEX", nullable = false)
    private Integer tierIndex;

    @Column(name = "TRB_LOWER", nullable = false, precision = 18, scale = 2)
    private BigDecimal trbLower;

    @Column(name = "TRB_UPPER", nullable = false, precision = 18, scale = 2)
    private BigDecimal trbUpper;

    @Column(name = "BAL_LOWER", nullable = false, precision = 18, scale = 2)
    private BigDecimal balanceLower;

    @Column(name = "BAL_UPPER", nullable = false, precision = 18, scale = 2)
    private BigDecimal balanceUpper;

    @Column(name = "BASE_RATE", nullable = false, precision = 19, scale = 9)
    private BigDecimal baseRate;

    @Column(name = "MARGIN_MULTIPLIER", nullable = false, precision = 19, scale = 9)
    private BigDecimal marginMultiplier;

    @Column(name = "MARGIN_ADDITIVE", nullable = false, precision = 19, scale = 9)
    private BigDecimal marginAdditive;

    @Column(name = "PCT_VARIANCE", nullable = false, precision = 19, scale = 9)
    private BigDecimal pctVariance;

    @Column(name = "BASE_SPREAD", nullable = false, precision = 19, scale = 9)
    private BigDecimal spread;

    @Column(name = "BONUS_SPREAD", nullable = false, precision = 19, scale = 9)
    private BigDecimal bonusSpread;

    @Column(name = "MIN_RATE", precision = 19, scale = 9)
    private BigDecimal minRate;

    @Column(name = "MAX_RATE", precision = 19, scale = 9)
    private BigDecimal maxRate;

    protected InterestTierEntity() {
    }

    public InterestTierEntity(String schemeId, Integer versionNo, Integer tierIndex, BigDecimal trbLower,
            BigDecimal trbUpper, BigDecimal balanceLower, BigDecimal balanceUpper, BigDecimal baseRate,
            BigDecimal marginMultiplier, BigDecimal marginAdditive, BigDecimal pctVariance, BigDecimal spread,
            BigDecimal bonusSpread, BigDecimal minRate, BigDecimal maxRate) {
        this.schemeId = schemeId;
        this.versionNo = versionNo;
        this.tierIndex = tierIndex;
        this.trbLower = trbLower;
        this.trbUpper = trbUpper;
        this.balanceLower = balanceLower;
        this.balanceUpper = balanceUpper;
        this.baseRate = baseRate;
        this.marginMultiplier = marginMultiplier;
        this.marginAdditive = marginAdditive;
        this.pctVariance = pctVariance;
        this.spread = spread;
        this.bonusSpread = bonusSpread;
        this.minRate = minRate;
        this.maxRate = maxRate;
    }

    public Integer versionNo() { return versionNo; }
    public Integer tierIndex() { return tierIndex; }
    public BigDecimal trbLower() { return trbLower; }
    public BigDecimal trbUpper() { return trbUpper; }
    public BigDecimal balanceLower() { return balanceLower; }
    public BigDecimal balanceUpper() { return balanceUpper; }
    public BigDecimal baseRate() { return baseRate; }
    public BigDecimal marginMultiplier() { return marginMultiplier; }
    public BigDecimal marginAdditive() { return marginAdditive; }
    public BigDecimal pctVariance() { return pctVariance; }
    public BigDecimal spread() { return spread; }
    public BigDecimal bonusSpread() { return bonusSpread; }
    public BigDecimal minRate() { return minRate; }
    public BigDecimal maxRate() { return maxRate; }
}
