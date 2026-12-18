package com.hsbc.obs.interest.domain.entity;

import com.hsbc.obs.interest.domain.CalcMode;
import com.hsbc.obs.interest.domain.DayOption;
import com.hsbc.obs.interest.domain.InterestType;
import com.hsbc.obs.interest.domain.ReconciliationStatus;
import com.hsbc.obs.interest.domain.TierMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "DAILY_ACCRUAL_LEDGER")
public class DailyAccrualEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "ACCRUAL_ID")
    private UUID accrualId;

    @Column(name = "ACCOUNT_ID", nullable = false, length = 20)
    private String accountId;

    @Column(name = "ACCRUAL_DATE", nullable = false)
    private LocalDate accrualDate;

    @Column(name = "DAY_END_BALANCE", nullable = false, precision = 18, scale = 2)
    private BigDecimal dayEndBalance;

    @Column(name = "APPLIED_RATE", nullable = false, precision = 19, scale = 9)
    private BigDecimal appliedRate;

    @Column(name = "DAILY_FACTOR", nullable = false, precision = 19, scale = 14)
    private BigDecimal dailyFactor;

    @Column(name = "RAW_AMOUNT", nullable = false, precision = 38, scale = 14)
    private BigDecimal rawAmount;

    @Column(name = "ACCRUED_AMOUNT", nullable = false, precision = 18, scale = 5)
    private BigDecimal accruedAmount;

    @Column(name = "DISPLAY_AMOUNT", nullable = false, precision = 18, scale = 2)
    private BigDecimal displayAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "INTEREST_TYPE", nullable = false, length = 10)
    private InterestType interestType;

    @Enumerated(EnumType.STRING)
    @Column(name = "DAY_OPTION", nullable = false, length = 1)
    private DayOption dayOption;

    @Enumerated(EnumType.STRING)
    @Column(name = "TIER_METHOD", nullable = false, length = 10)
    private TierMethod tierMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "CALC_MODE", nullable = false, length = 10)
    private CalcMode calcMode;

    @Column(name = "SCHEME_ID", nullable = false, length = 20)
    private String schemeId;

    @Column(name = "DAYS_IN_YEAR", nullable = false)
    private Integer daysInYear;

    @Column(name = "ELAPSED_DAYS", nullable = false)
    private Integer elapsedDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "RECONCILIATION_STATUS", nullable = false, length = 15)
    private ReconciliationStatus reconciliationStatus;

    @Column(name = "ROUTING_CODE", length = 40)
    private String routingCode;

    @Column(name = "IDEMPOTENCY_KEY", nullable = false, unique = true, length = 64)
    private String idempotencyKey;

    @Lob
    @Column(name = "TIER_SLICES_JSON", nullable = false)
    private String tierSlicesJson;

    @Lob
    @Column(name = "INTERVAL_JSON", nullable = false)
    private String intervalJson;

    protected DailyAccrualEntity() {
    }

    public DailyAccrualEntity(String accountId, LocalDate accrualDate, BigDecimal dayEndBalance,
            BigDecimal appliedRate, BigDecimal dailyFactor, BigDecimal rawAmount, BigDecimal accruedAmount,
            BigDecimal displayAmount, InterestType interestType, DayOption dayOption, TierMethod tierMethod,
            CalcMode calcMode, String schemeId, Integer daysInYear, Integer elapsedDays,
            ReconciliationStatus reconciliationStatus, String routingCode, String idempotencyKey,
            String tierSlicesJson, String intervalJson) {
        this.accountId = accountId;
        this.accrualDate = accrualDate;
        this.dayEndBalance = dayEndBalance;
        this.appliedRate = appliedRate;
        this.dailyFactor = dailyFactor;
        this.rawAmount = rawAmount;
        this.accruedAmount = accruedAmount;
        this.displayAmount = displayAmount;
        this.interestType = interestType;
        this.dayOption = dayOption;
        this.tierMethod = tierMethod;
        this.calcMode = calcMode;
        this.schemeId = schemeId;
        this.daysInYear = daysInYear;
        this.elapsedDays = elapsedDays;
        this.reconciliationStatus = reconciliationStatus;
        this.routingCode = routingCode;
        this.idempotencyKey = idempotencyKey;
        this.tierSlicesJson = tierSlicesJson;
        this.intervalJson = intervalJson;
    }

    public UUID accrualId() { return accrualId; }
    public String accountId() { return accountId; }
    public LocalDate accrualDate() { return accrualDate; }
    public BigDecimal dayEndBalance() { return dayEndBalance; }
    public BigDecimal appliedRate() { return appliedRate; }
    public BigDecimal dailyFactor() { return dailyFactor; }
    public BigDecimal rawAmount() { return rawAmount; }
    public BigDecimal accruedAmount() { return accruedAmount; }
    public BigDecimal displayAmount() { return displayAmount; }
    public InterestType interestType() { return interestType; }
    public DayOption dayOption() { return dayOption; }
    public TierMethod tierMethod() { return tierMethod; }
    public CalcMode calcMode() { return calcMode; }
    public String schemeId() { return schemeId; }
    public Integer daysInYear() { return daysInYear; }
    public Integer elapsedDays() { return elapsedDays; }
    public ReconciliationStatus reconciliationStatus() { return reconciliationStatus; }
    public String routingCode() { return routingCode; }
    public String idempotencyKey() { return idempotencyKey; }
    public String tierSlicesJson() { return tierSlicesJson; }
    public String intervalJson() { return intervalJson; }
}
