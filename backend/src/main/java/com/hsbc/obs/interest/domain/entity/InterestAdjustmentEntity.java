package com.hsbc.obs.interest.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "INTEREST_ADJUSTMENT_LOG")
public class InterestAdjustmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "ADJUSTMENT_ID")
    private UUID adjustmentId;

    @Column(name = "ACCOUNT_ID", nullable = false, length = 20)
    private String accountId;

    @Column(name = "VALUE_DATE", nullable = false)
    private LocalDate valueDate;

    @Column(name = "POSTING_DATE", nullable = false)
    private LocalDate postingDate;

    @Column(name = "ORIGINAL_ACCRUAL", nullable = false, precision = 18, scale = 5)
    private BigDecimal originalAccrual;

    @Column(name = "REVISED_ACCRUAL", nullable = false, precision = 18, scale = 5)
    private BigDecimal revisedAccrual;

    @Column(name = "DELTA_AMOUNT", nullable = false, precision = 18, scale = 5)
    private BigDecimal deltaAmount;

    @Column(name = "IDEMPOTENCY_KEY", nullable = false, unique = true, length = 64)
    private String idempotencyKey;

    @Column(name = "REASON_CODE", nullable = false, length = 20)
    private String reasonCode;

    protected InterestAdjustmentEntity() {
    }

    public InterestAdjustmentEntity(String accountId, LocalDate valueDate, LocalDate postingDate,
            BigDecimal originalAccrual, BigDecimal revisedAccrual, BigDecimal deltaAmount,
            String idempotencyKey, String reasonCode) {
        this.accountId = accountId;
        this.valueDate = valueDate;
        this.postingDate = postingDate;
        this.originalAccrual = originalAccrual;
        this.revisedAccrual = revisedAccrual;
        this.deltaAmount = deltaAmount;
        this.idempotencyKey = idempotencyKey;
        this.reasonCode = reasonCode;
    }

    public UUID adjustmentId() { return adjustmentId; }
    public String accountId() { return accountId; }
    public LocalDate valueDate() { return valueDate; }
    public LocalDate postingDate() { return postingDate; }
    public BigDecimal originalAccrual() { return originalAccrual; }
    public BigDecimal revisedAccrual() { return revisedAccrual; }
    public BigDecimal deltaAmount() { return deltaAmount; }
    public String idempotencyKey() { return idempotencyKey; }
    public String reasonCode() { return reasonCode; }
}
