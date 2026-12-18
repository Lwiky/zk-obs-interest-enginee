package com.hsbc.obs.interest.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@IdClass(MarketRateKey.class)
@Table(name = "MARKET_RATE_FIXING")
public class MarketRateFixingEntity {

    @Id
    @Column(name = "RATE_CODE", length = 20)
    private String rateCode;

    @Id
    @Column(name = "FIXING_DATE")
    private LocalDate fixingDate;

    @Column(name = "TENOR", nullable = false, length = 10)
    private String tenor;

    @Column(name = "APPLIED_RATE", precision = 19, scale = 9)
    private BigDecimal appliedRate;

    @Column(name = "STATUS", nullable = false, length = 10)
    private String status;

    @Column(name = "FALLBACK_RATE_CODE", length = 20)
    private String fallbackRateCode;

    protected MarketRateFixingEntity() {
    }

    public MarketRateFixingEntity(String rateCode, LocalDate fixingDate, String tenor, BigDecimal appliedRate,
            String status, String fallbackRateCode) {
        this.rateCode = rateCode;
        this.fixingDate = fixingDate;
        this.tenor = tenor;
        this.appliedRate = appliedRate;
        this.status = status;
        this.fallbackRateCode = fallbackRateCode;
    }

    public String rateCode() { return rateCode; }
    public LocalDate fixingDate() { return fixingDate; }
    public String tenor() { return tenor; }
    public BigDecimal appliedRate() { return appliedRate; }
    public String status() { return status; }
    public String fallbackRateCode() { return fallbackRateCode; }
}
