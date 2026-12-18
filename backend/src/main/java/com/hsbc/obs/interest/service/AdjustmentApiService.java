package com.hsbc.obs.interest.service;

import com.hsbc.obs.interest.api.dto.AdjustmentRequest;
import com.hsbc.obs.interest.api.dto.AdjustmentResponse;
import com.hsbc.obs.interest.domain.DayOption;
import com.hsbc.obs.interest.domain.entity.InterestAdjustmentEntity;
import com.hsbc.obs.interest.domain.entity.ReconciliationBalanceEntity;
import com.hsbc.obs.interest.engine.AdjustmentCalculationService;
import com.hsbc.obs.interest.engine.DomainException;
import com.hsbc.obs.interest.repository.AccountInterestProfileRepository;
import com.hsbc.obs.interest.repository.InterestAdjustmentRepository;
import com.hsbc.obs.interest.repository.ReconciliationBalanceRepository;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdjustmentApiService {

    private final InterestAdjustmentRepository adjustmentRepository;
    private final AccountInterestProfileRepository profileRepository;
    private final ReconciliationBalanceRepository reconciliationRepository;
    private final AdjustmentCalculationService calculationService;
    private final AuditService auditService;

    public AdjustmentApiService(
            InterestAdjustmentRepository adjustmentRepository,
            AccountInterestProfileRepository profileRepository,
            ReconciliationBalanceRepository reconciliationRepository,
            AdjustmentCalculationService calculationService,
            AuditService auditService) {
        this.adjustmentRepository = adjustmentRepository;
        this.profileRepository = profileRepository;
        this.reconciliationRepository = reconciliationRepository;
        this.calculationService = calculationService;
        this.auditService = auditService;
    }

    @Transactional
    public OperationResult<AdjustmentResponse> create(AdjustmentRequest request, String actor) {
        var existing = adjustmentRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            return OperationResult.replay(toResponse(existing.get(), true));
        }
        profileRepository.findById(request.accountId())
                .orElseThrow(() -> new DomainException("ACCOUNT_NOT_FOUND", "Account profile not found", HttpStatus.NOT_FOUND));
        if (!request.postingDate().isAfter(request.valueDate()) && !request.postingDate().isEqual(request.valueDate())) {
            throw new DomainException("VALIDATION_ERROR", "postingDate must not precede valueDate", HttpStatus.BAD_REQUEST);
        }
        var delta = calculationService.calculate(
                new BigDecimal(request.balanceDelta()), new BigDecimal(request.annualRate()), request.elapsedDays(),
                DayOption.valueOf(request.dayCountMethod()), request.valueDate());
        InterestAdjustmentEntity saved = adjustmentRepository.save(new InterestAdjustmentEntity(
                request.accountId(), request.valueDate(), request.postingDate(), delta.originalAccrual(),
                delta.revisedAccrual(), delta.deltaAmount(), request.idempotencyKey(), request.reasonCode()));
        ReconciliationBalanceEntity record = reconciliationRepository.findById(request.accountId())
                .orElseGet(() -> reconciliationRepository.save(new ReconciliationBalanceEntity(
                        request.accountId(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.ZERO, com.hsbc.obs.interest.domain.ReconciliationStatus.BALANCED)));
        record.applyAdjustment(delta.deltaAmount(), com.hsbc.obs.interest.domain.ReconciliationStatus.BALANCED);
        reconciliationRepository.save(record);
        auditService.record("CREATE_ADJUSTMENT", actor, request.accountId(), "delta=" + delta.deltaAmount());
        return OperationResult.created(toResponse(saved, false));
    }

    private AdjustmentResponse toResponse(InterestAdjustmentEntity entity, boolean duplicate) {
        return new AdjustmentResponse(
                entity.adjustmentId().toString(), entity.accountId(), entity.originalAccrual().toPlainString(),
                entity.revisedAccrual().toPlainString(), entity.deltaAmount().toPlainString(), duplicate);
    }
}
