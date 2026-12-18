package com.hsbc.obs.interest.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hsbc.obs.interest.api.dto.CalculationRequest;
import com.hsbc.obs.interest.api.dto.CalculationResponse;
import com.hsbc.obs.interest.api.dto.DailyAccrualResponse;
import com.hsbc.obs.interest.domain.CalculationInput;
import com.hsbc.obs.interest.domain.CalculationResult;
import com.hsbc.obs.interest.domain.IntervalChange;
import com.hsbc.obs.interest.domain.SchemeDefinition;
import com.hsbc.obs.interest.domain.entity.AccountInterestProfileEntity;
import com.hsbc.obs.interest.domain.entity.DailyAccrualEntity;
import com.hsbc.obs.interest.domain.entity.MarketRateFixingEntity;
import com.hsbc.obs.interest.domain.entity.ReconciliationBalanceEntity;
import com.hsbc.obs.interest.engine.DecimalMath;
import com.hsbc.obs.interest.engine.DomainException;
import com.hsbc.obs.interest.engine.InterestCalculationEngine;
import com.hsbc.obs.interest.repository.AccountInterestProfileRepository;
import com.hsbc.obs.interest.repository.DailyAccrualRepository;
import com.hsbc.obs.interest.repository.MarketRateFixingRepository;
import com.hsbc.obs.interest.repository.ReconciliationBalanceRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InterestApiService {

    private final AccountInterestProfileRepository profileRepository;
    private final SchemeResolutionService schemeResolutionService;
    private final MarketRateFixingRepository marketRateRepository;
    private final DailyAccrualRepository accrualRepository;
    private final ReconciliationBalanceRepository reconciliationRepository;
    private final InterestCalculationEngine engine;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public InterestApiService(
            AccountInterestProfileRepository profileRepository,
            SchemeResolutionService schemeResolutionService,
            MarketRateFixingRepository marketRateRepository,
            DailyAccrualRepository accrualRepository,
            ReconciliationBalanceRepository reconciliationRepository,
            InterestCalculationEngine engine,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.profileRepository = profileRepository;
        this.schemeResolutionService = schemeResolutionService;
        this.marketRateRepository = marketRateRepository;
        this.accrualRepository = accrualRepository;
        this.reconciliationRepository = reconciliationRepository;
        this.engine = engine;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public OperationResult<CalculationResponse> calculate(CalculationRequest request, String actor) {
        String key = request.idempotencyKey() == null || request.idempotencyKey().isBlank()
                ? derivedKey(request)
                : request.idempotencyKey();
        var existing = accrualRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return OperationResult.replay(toResponse(existing.get(), true));
        }

        AccountInterestProfileEntity profile = profileRepository.findById(request.accountId())
                .orElseThrow(() -> new DomainException("ACCOUNT_NOT_FOUND", "Account profile not found", HttpStatus.NOT_FOUND));
        SchemeResolutionService.ResolvedScheme resolved = resolvePricing(profile, request.calculationDate());
        CalculationInput input = toDomain(request, profile, resolved.definition());
        CalculationResult result = engine.calculate(input);

        String slicesJson = writeJson(toSliceDtos(result));
        String intervalJson = writeJson(toIntervalDtos(result));
        DailyAccrualEntity entity = new DailyAccrualEntity(
                request.accountId(), request.calculationDate(), input.dayEndLedgerBalance(),
                result.appliedRate(), result.dailyRateFactor(), result.rawCalculatedAmount(),
                result.dailyAccrualStored(), result.displayAmount(), result.interestType(),
                result.dayCountMethod(), result.tierMethod(), result.calcMode(), result.resolvedSchemeId(),
                result.daysInYear(), result.elapsedDays(), result.reconciliationStatus(), result.routingCode(),
                key, slicesJson, intervalJson);
        DailyAccrualEntity saved = accrualRepository.save(entity);
        applyAccrual(input, result);
        auditService.record("CALCULATE_INTEREST", actor, request.accountId(),
                "scheme=" + result.resolvedSchemeId() + ", accrual=" + result.dailyAccrualStored());
        return OperationResult.created(toResponse(saved, false));
    }

    @Transactional(readOnly = true)
    public CalculationResponse getCalculation(String calculationId) {
        UUID id;
        try {
            id = UUID.fromString(calculationId);
        } catch (IllegalArgumentException ex) {
            throw new DomainException("VALIDATION_ERROR", "calculationId must be a UUID", HttpStatus.BAD_REQUEST);
        }
        return accrualRepository.findById(id)
                .map(entity -> toResponse(entity, false))
                .orElseThrow(() -> new DomainException("CALCULATION_NOT_FOUND", "Calculation not found", HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<DailyAccrualResponse> accruals(String accountId) {
        profileRepository.findById(accountId)
                .orElseThrow(() -> new DomainException("ACCOUNT_NOT_FOUND", "Account profile not found", HttpStatus.NOT_FOUND));
        return accrualRepository.findByAccountIdOrderByAccrualDate(accountId).stream()
                .map(entity -> new DailyAccrualResponse(
                        entity.accrualId().toString(), entity.accountId(), entity.accrualDate(),
                        entity.dayEndBalance(), entity.appliedRate(), entity.dailyFactor(),
                        entity.accruedAmount(), entity.interestType().name(), entity.reconciliationStatus().name()))
                .toList();
    }

    private SchemeResolutionService.ResolvedScheme resolvePricing(AccountInterestProfileEntity profile, LocalDate date) {
        SchemeResolutionService.ResolvedScheme resolved = schemeResolutionService.resolve(profile, date);
        SchemeDefinition scheme = resolved.definition();
        if ("FIXED".equals(scheme.baseRateCode())) {
            return resolved;
        }
        MarketRateFixingEntity fixing = marketRateRepository
                .findByRateCodeAndFixingDate(scheme.baseRateCode(), date)
                .orElseThrow(() -> new DomainException(
                        "MARKET_FIXING_MISSING", "Missing market fixing " + scheme.baseRateCode(), HttpStatus.UNPROCESSABLE_ENTITY));
        if ("AVAILABLE".equals(fixing.status())) {
            return resolved.withFixedRate(fixing.appliedRate());
        }
        if (fixing.fallbackRateCode() != null) {
            BigDecimal fallback = marketRateRepository
                    .findByRateCodeOrderByFixingDateDesc(fixing.fallbackRateCode())
                    .stream()
                    .filter(candidate -> !candidate.fixingDate().isAfter(date))
                    .filter(candidate -> "AVAILABLE".equals(candidate.status()))
                    .findFirst()
                    .map(MarketRateFixingEntity::appliedRate)
                    .orElseThrow(() -> new DomainException(
                            "MARKET_FIXING_MISSING", "Configured fallback fixing is unavailable", HttpStatus.UNPROCESSABLE_ENTITY));
            auditService.record("MARKET_FALLBACK_APPLIED", "system", profile.accountId(),
                    "required=" + scheme.baseRateCode() + ", fallback=" + fixing.fallbackRateCode());
            return resolved.withFixedRate(fallback);
        }
        throw new DomainException("MARKET_FIXING_MISSING", "Missing fixing and no configured fallback", HttpStatus.UNPROCESSABLE_ENTITY);
    }

    private CalculationInput toDomain(
            CalculationRequest request, AccountInterestProfileEntity profile, SchemeDefinition scheme) {
        return new CalculationInput(
                request.accountId(),
                request.currency(),
                request.calculationDate(),
                request.nextProcessingDate(),
                new BigDecimal(request.dayEndLedgerBalance()),
                new BigDecimal(request.totalRelationshipBalance()),
                new BigDecimal(request.openingAccruedInterest()),
                request.isStaff(),
                request.nciExemption(),
                scheme,
                request.intervalChanges() == null ? List.of() : request.intervalChanges().stream()
                        .map(change -> new IntervalChange(
                                change.effectiveDate(),
                                change.annualRate() == null ? null : new BigDecimal(change.annualRate()),
                                change.balance() == null ? null : new BigDecimal(change.balance())))
                        .toList());
    }

    private void applyAccrual(CalculationInput input, CalculationResult result) {
        if (result.routingCode() != null) {
            return;
        }
        ReconciliationBalanceEntity record = reconciliationRepository.findById(input.accountId())
                .orElseGet(() -> {
                    BigDecimal opening = input.openingAccruedInterest();
                    return reconciliationRepository.save(new ReconciliationBalanceEntity(
                            input.accountId(), opening, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, opening, result.reconciliationStatus()));
                });
        record.applyAccrual(result.dailyAccrualStored(), result.reconciliationStatus());
        reconciliationRepository.save(record);
    }

    private String derivedKey(CalculationRequest request) {
        String canonical = String.join("|",
                request.accountId(), request.currency(), request.calculationDate().toString(),
                request.nextProcessingDate().toString(), request.dayEndLedgerBalance(),
                request.totalRelationshipBalance(), request.openingAccruedInterest(),
                String.valueOf(request.isStaff()), String.valueOf(request.nciExemption()),
                String.valueOf(request.intervalChanges()));
        return "CALC-" + UUID.nameUUIDFromBytes(canonical.getBytes(StandardCharsets.UTF_8));
    }

    private CalculationResponse toResponse(DailyAccrualEntity entity, boolean duplicate) {
        return new CalculationResponse(
                entity.accrualId().toString(), entity.accountId(), entity.accrualDate(), entity.schemeId(),
                entity.dayOption().name(), entity.daysInYear(), entity.elapsedDays(), entity.tierMethod().name(),
                entity.calcMode().name(), dec(entity.appliedRate()), dec(entity.dailyFactor()),
                dec(entity.rawAmount()), dec(entity.accruedAmount()), dec(entity.displayAmount()),
                entity.interestType().name(), entity.reconciliationStatus().name(),
                readJson(entity.tierSlicesJson(), new TypeReference<List<CalculationResponse.TierSliceDto>>() {}),
                readJson(entity.intervalJson(), new TypeReference<List<CalculationResponse.IntervalBreakdownDto>>() {}),
                entity.routingCode(), duplicate);
    }

    private List<CalculationResponse.TierSliceDto> toSliceDtos(CalculationResult result) {
        return result.tierSlices().stream()
                .map(slice -> new CalculationResponse.TierSliceDto(
                        slice.tierIndex(), dec(slice.lowerBound()), dec(slice.upperBound()), dec(slice.balance()),
                        dec(slice.annualRate()), dec(slice.dailyRateFactor()), dec(slice.accruedAmount())))
                .toList();
    }

    private List<CalculationResponse.IntervalBreakdownDto> toIntervalDtos(CalculationResult result) {
        return result.intervalBreakdowns().stream()
                .map(interval -> new CalculationResponse.IntervalBreakdownDto(
                        interval.startDate(), interval.endDate(), interval.days(), dec(interval.annualRate()),
                        dec(interval.accruedAmount())))
                .toList();
    }

    private String dec(BigDecimal value) {
        return value == null ? null : value.toPlainString();
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize calculation details", ex);
        }
    }

    private <T> T readJson(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to deserialize calculation details", ex);
        }
    }
}
