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
@Table(name = "INTEREST_POSTING_INSTRUCTION")
public class PostingInstructionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "INSTRUCTION_ID")
    private UUID instructionId;

    @Column(name = "ACCOUNT_ID", nullable = false, length = 20)
    private String accountId;

    @Column(name = "PERIOD_START", nullable = false)
    private LocalDate periodStart;

    @Column(name = "PERIOD_END", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "TOTAL_INTEREST", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalInterest;

    @Column(name = "POSTING_TYPE", nullable = false, length = 15)
    private String postingType;

    @Column(name = "IDEMPOTENCY_KEY", nullable = false, unique = true, length = 64)
    private String idempotencyKey;

    @Column(name = "STATUS", nullable = false, length = 15)
    private String status;

    protected PostingInstructionEntity() {
    }

    public PostingInstructionEntity(String accountId, LocalDate periodStart, LocalDate periodEnd,
            BigDecimal totalInterest, String postingType, String idempotencyKey, String status) {
        this.accountId = accountId;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.totalInterest = totalInterest;
        this.postingType = postingType;
        this.idempotencyKey = idempotencyKey;
        this.status = status;
    }

    public UUID instructionId() { return instructionId; }
    public String accountId() { return accountId; }
    public LocalDate periodStart() { return periodStart; }
    public LocalDate periodEnd() { return periodEnd; }
    public BigDecimal totalInterest() { return totalInterest; }
    public String postingType() { return postingType; }
    public String idempotencyKey() { return idempotencyKey; }
    public String status() { return status; }
}
