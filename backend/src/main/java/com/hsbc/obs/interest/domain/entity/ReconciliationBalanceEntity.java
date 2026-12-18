package com.hsbc.obs.interest.domain.entity;

import com.hsbc.obs.interest.domain.ReconciliationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "RECONCILIATION_BALANCE")
public class ReconciliationBalanceEntity {

    @Id
    @Column(name = "ACCOUNT_ID", length = 20)
    private String accountId;

    @Column(name = "OPENING_ACCRUAL", nullable = false, precision = 18, scale = 5)
    private BigDecimal openingAccrual;

    @Column(name = "DAILY_ACCRUALS", nullable = false, precision = 18, scale = 5)
    private BigDecimal dailyAccruals;

    @Column(name = "ADJUSTMENTS", nullable = false, precision = 18, scale = 5)
    private BigDecimal adjustments;

    @Column(name = "CAPITALIZED_AMOUNT", nullable = false, precision = 18, scale = 5)
    private BigDecimal capitalizedAmount;

    @Column(name = "CLOSING_ACCRUAL", nullable = false, precision = 18, scale = 5)
    private BigDecimal closingAccrual;

    @Enumerated(EnumType.STRING)
    @Column(name = "RECONCILIATION_STATUS", nullable = false, length = 15)
    private ReconciliationStatus status;

    protected ReconciliationBalanceEntity() {
    }

    public ReconciliationBalanceEntity(String accountId, BigDecimal openingAccrual, BigDecimal dailyAccruals,
            BigDecimal adjustments, BigDecimal capitalizedAmount, BigDecimal closingAccrual,
            ReconciliationStatus status) {
        this.accountId = accountId;
        this.openingAccrual = openingAccrual;
        this.dailyAccruals = dailyAccruals;
        this.adjustments = adjustments;
        this.capitalizedAmount = capitalizedAmount;
        this.closingAccrual = closingAccrual;
        this.status = status;
    }

    public String accountId() { return accountId; }
    public BigDecimal openingAccrual() { return openingAccrual; }
    public BigDecimal dailyAccruals() { return dailyAccruals; }
    public BigDecimal adjustments() { return adjustments; }
    public BigDecimal capitalizedAmount() { return capitalizedAmount; }
    public BigDecimal closingAccrual() { return closingAccrual; }
    public ReconciliationStatus status() { return status; }

    public void applyAccrual(BigDecimal amount, ReconciliationStatus status) {
        this.dailyAccruals = this.dailyAccruals.add(amount);
        this.closingAccrual = this.closingAccrual.add(amount);
        this.status = status;
    }

    public void applyAdjustment(BigDecimal amount, ReconciliationStatus status) {
        this.adjustments = this.adjustments.add(amount);
        this.closingAccrual = this.closingAccrual.add(amount);
        this.status = status;
    }

    public void capitalize(BigDecimal amount, ReconciliationStatus status) {
        this.capitalizedAmount = this.capitalizedAmount.add(amount);
        this.closingAccrual = this.closingAccrual.subtract(amount);
        this.status = status;
    }
}
