package com.hsbc.obs.interest.service;

import com.hsbc.obs.interest.api.dto.CapitalizationRequest;
import com.hsbc.obs.interest.api.dto.CapitalizationResponse;
import com.hsbc.obs.interest.domain.ReconciliationStatus;
import com.hsbc.obs.interest.domain.entity.PostingInstructionEntity;
import com.hsbc.obs.interest.domain.entity.ReconciliationBalanceEntity;
import com.hsbc.obs.interest.engine.DomainException;
import com.hsbc.obs.interest.engine.ReconciliationCalculator;
import com.hsbc.obs.interest.repository.AccountInterestProfileRepository;
import com.hsbc.obs.interest.repository.PostingInstructionRepository;
import com.hsbc.obs.interest.repository.ReconciliationBalanceRepository;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CapitalizationApiService {

    private final PostingInstructionRepository postingRepository;
    private final AccountInterestProfileRepository profileRepository;
    private final ReconciliationBalanceRepository reconciliationRepository;
    private final ReconciliationCalculator calculator;
    private final AuditService auditService;

    public CapitalizationApiService(
            PostingInstructionRepository postingRepository,
            AccountInterestProfileRepository profileRepository,
            ReconciliationBalanceRepository reconciliationRepository,
            ReconciliationCalculator calculator,
            AuditService auditService) {
        this.postingRepository = postingRepository;
        this.profileRepository = profileRepository;
        this.reconciliationRepository = reconciliationRepository;
        this.calculator = calculator;
        this.auditService = auditService;
    }

    @Transactional
    public OperationResult<CapitalizationResponse> create(CapitalizationRequest request, String actor) {
        var existing = postingRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            return OperationResult.replay(toResponse(existing.get().accountId(), existing.get(), true));
        }
        if (!request.periodEnd().isAfter(request.periodStart()) && !request.periodEnd().isEqual(request.periodStart())) {
            throw new DomainException("VALIDATION_ERROR", "periodEnd must not precede periodStart", HttpStatus.BAD_REQUEST);
        }
        profileRepository.findById(request.accountId())
                .orElseThrow(() -> new DomainException("ACCOUNT_NOT_FOUND", "Account profile not found", HttpStatus.NOT_FOUND));
        ReconciliationBalanceEntity record = reconciliationRepository.findById(request.accountId())
                .orElseThrow(() -> new DomainException("RECONCILIATION_NOT_FOUND", "No reconciliation position for account", HttpStatus.NOT_FOUND));
        BigDecimal remainingAccrual = record.closingAccrual();
        BigDecimal cumulativeCapitalized = record.capitalizedAmount().add(remainingAccrual);
        var proof = calculator.prove(
                record.openingAccrual(), record.dailyAccruals(), record.adjustments(), cumulativeCapitalized);
        if (proof.status() != ReconciliationStatus.BALANCED) {
            throw new DomainException("RECONCILIATION_MISMATCH", "Capitalization would leave a reconciliation mismatch", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        PostingInstructionEntity saved = postingRepository.save(new PostingInstructionEntity(
                request.accountId(), request.periodStart(), request.periodEnd(),
                remainingAccrual.setScale(2, java.math.RoundingMode.HALF_UP),
                "CAPITALIZE", request.idempotencyKey(), "EMITTED"));
        record.capitalize(remainingAccrual, ReconciliationStatus.BALANCED);
        reconciliationRepository.save(record);
        auditService.record("CREATE_CAPITALIZATION", actor, request.accountId(), "amount=" + remainingAccrual);
        return OperationResult.created(toResponse(request.accountId(), saved, false));
    }

    private CapitalizationResponse toResponse(String accountId, PostingInstructionEntity posting, boolean duplicate) {
        ReconciliationBalanceEntity record = reconciliationRepository.findById(accountId)
                .orElseThrow(() -> new DomainException("RECONCILIATION_NOT_FOUND", "No reconciliation position for account", HttpStatus.NOT_FOUND));
        return new CapitalizationResponse(
                accountId,
                record.openingAccrual().toPlainString(),
                record.dailyAccruals().toPlainString(),
                record.adjustments().toPlainString(),
                record.capitalizedAmount().toPlainString(),
                record.closingAccrual().toPlainString(),
                record.status().name(),
                duplicate,
                posting.instructionId().toString());
    }
}
