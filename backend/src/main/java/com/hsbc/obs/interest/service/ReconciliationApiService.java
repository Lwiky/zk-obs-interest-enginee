package com.hsbc.obs.interest.service;

import com.hsbc.obs.interest.api.dto.ReconciliationResponse;
import com.hsbc.obs.interest.domain.ReconciliationStatus;
import com.hsbc.obs.interest.domain.entity.ReconciliationBalanceEntity;
import com.hsbc.obs.interest.engine.DomainException;
import com.hsbc.obs.interest.repository.AccountInterestProfileRepository;
import com.hsbc.obs.interest.repository.ReconciliationBalanceRepository;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReconciliationApiService {

    private final ReconciliationBalanceRepository reconciliationRepository;
    private final AccountInterestProfileRepository profileRepository;

    public ReconciliationApiService(
            ReconciliationBalanceRepository reconciliationRepository,
            AccountInterestProfileRepository profileRepository) {
        this.reconciliationRepository = reconciliationRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public ReconciliationResponse get(String accountId) {
        profileRepository.findById(accountId)
                .orElseThrow(() -> new DomainException("ACCOUNT_NOT_FOUND", "Account profile not found", HttpStatus.NOT_FOUND));
        ReconciliationBalanceEntity record = reconciliationRepository.findById(accountId)
                .orElse(new ReconciliationBalanceEntity(
                        accountId, zero(), zero(), zero(), zero(), zero(), ReconciliationStatus.BALANCED));
        return new ReconciliationResponse(
                accountId,
                record.openingAccrual().toPlainString(),
                record.dailyAccruals().toPlainString(),
                record.adjustments().toPlainString(),
                record.capitalizedAmount().toPlainString(),
                record.closingAccrual().toPlainString(),
                record.status().name());
    }

    private BigDecimal zero() {
        return new BigDecimal("0.00000");
    }
}
