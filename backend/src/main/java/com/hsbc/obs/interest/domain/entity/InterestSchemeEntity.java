package com.hsbc.obs.interest.domain.entity;

import com.hsbc.obs.interest.domain.CalcMode;
import com.hsbc.obs.interest.domain.DayOption;
import com.hsbc.obs.interest.domain.TierMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@IdClass(SchemeKey.class)
@Table(name = "INTEREST_SCHEME_DEF")
public class InterestSchemeEntity {

    @Id
    @Column(name = "SCHEME_ID", length = 20)
    private String schemeId;

    @Id
    @Column(name = "VERSION_NO")
    private Integer versionNo;

    @Column(name = "SCHEME_NAME", nullable = false, length = 50)
    private String schemeName;

    @Enumerated(EnumType.STRING)
    @Column(name = "CALC_MODE", nullable = false, length = 10)
    private CalcMode calcMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "TIER_METHOD", nullable = false, length = 10)
    private TierMethod tierMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "DAY_OPTION", nullable = false, length = 1)
    private DayOption dayOption;

    @Column(name = "BASE_RATE_CODE", nullable = false, length = 20)
    private String baseRateCode;

    @Column(name = "FIXED_RATE", precision = 19, scale = 9)
    private BigDecimal fixedRate;

    @Column(name = "MARGIN_MULTIPLIER", nullable = false, precision = 19, scale = 9)
    private BigDecimal marginMultiplier;

    @Column(name = "MARGIN_ADDITIVE", nullable = false, precision = 19, scale = 9)
    private BigDecimal marginAdditive;

    @Column(name = "EFFECTIVE_FROM", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "EFFECTIVE_TO")
    private LocalDate effectiveTo;

    protected InterestSchemeEntity() {
    }

    public InterestSchemeEntity(String schemeId, Integer versionNo, String schemeName, CalcMode calcMode,
            TierMethod tierMethod, DayOption dayOption, String baseRateCode, BigDecimal fixedRate,
            BigDecimal marginMultiplier, BigDecimal marginAdditive, LocalDate effectiveFrom, LocalDate effectiveTo) {
        this.schemeId = schemeId;
        this.versionNo = versionNo;
        this.schemeName = schemeName;
        this.calcMode = calcMode;
        this.tierMethod = tierMethod;
        this.dayOption = dayOption;
        this.baseRateCode = baseRateCode;
        this.fixedRate = fixedRate;
        this.marginMultiplier = marginMultiplier;
        this.marginAdditive = marginAdditive;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
    }

    public String schemeId() { return schemeId; }
    public Integer versionNo() { return versionNo; }
    public String schemeName() { return schemeName; }
    public CalcMode calcMode() { return calcMode; }
    public TierMethod tierMethod() { return tierMethod; }
    public DayOption dayOption() { return dayOption; }
    public String baseRateCode() { return baseRateCode; }
    public BigDecimal fixedRate() { return fixedRate; }
    public BigDecimal marginMultiplier() { return marginMultiplier; }
    public BigDecimal marginAdditive() { return marginAdditive; }
    public LocalDate effectiveFrom() { return effectiveFrom; }
    public LocalDate effectiveTo() { return effectiveTo; }
}
