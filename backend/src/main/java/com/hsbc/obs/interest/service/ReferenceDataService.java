package com.hsbc.obs.interest.service;

import com.hsbc.obs.interest.api.dto.MarketRateResponse;
import com.hsbc.obs.interest.api.dto.SchemeResponse;
import com.hsbc.obs.interest.domain.entity.MarketRateFixingEntity;
import com.hsbc.obs.interest.repository.InterestSchemeRepository;
import com.hsbc.obs.interest.repository.MarketRateFixingRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReferenceDataService {

    private final InterestSchemeRepository schemeRepository;
    private final MarketRateFixingRepository marketRateRepository;

    public ReferenceDataService(InterestSchemeRepository schemeRepository, MarketRateFixingRepository marketRateRepository) {
        this.schemeRepository = schemeRepository;
        this.marketRateRepository = marketRateRepository;
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> schemes() {
        return schemeRepository.findAll().stream()
                .map(entity -> new SchemeResponse(
                        entity.schemeId(), entity.schemeName(), entity.calcMode().name(), entity.tierMethod().name(),
                        entity.dayOption().name(), entity.baseRateCode(), entity.effectiveFrom(), entity.effectiveTo()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MarketRateResponse> marketRates(LocalDate fixingDate) {
        List<MarketRateFixingEntity> entities = fixingDate == null
                ? marketRateRepository.findAll()
                : marketRateRepository.findByFixingDate(fixingDate);
        return entities.stream()
                .map(entity -> new MarketRateResponse(
                        entity.rateCode(), entity.fixingDate(), entity.tenor(),
                        entity.appliedRate() == null ? null : entity.appliedRate().toPlainString(),
                        entity.status(), entity.fallbackRateCode()))
                .toList();
    }
}
