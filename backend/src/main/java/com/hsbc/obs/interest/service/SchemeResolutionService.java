package com.hsbc.obs.interest.service;

import com.hsbc.obs.interest.domain.SchemeDefinition;
import com.hsbc.obs.interest.domain.TierDefinition;
import com.hsbc.obs.interest.domain.entity.AccountInterestProfileEntity;
import com.hsbc.obs.interest.domain.entity.InterestSchemeEntity;
import com.hsbc.obs.interest.domain.entity.InterestTierEntity;
import com.hsbc.obs.interest.engine.DomainException;
import com.hsbc.obs.interest.repository.InterestSchemeRepository;
import com.hsbc.obs.interest.repository.InterestTierRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class SchemeResolutionService {

    private final InterestSchemeRepository schemeRepository;
    private final InterestTierRepository tierRepository;

    public SchemeResolutionService(InterestSchemeRepository schemeRepository, InterestTierRepository tierRepository) {
        this.schemeRepository = schemeRepository;
        this.tierRepository = tierRepository;
    }

    public ResolvedScheme resolve(AccountInterestProfileEntity profile, LocalDate calculationDate) {
        String schemeId = profile.schemeId();
        if (profile.schemeOverrideId() != null
                && profile.overrideFromDate() != null
                && profile.overrideToDate() != null
                && !calculationDate.isBefore(profile.overrideFromDate())
                && !calculationDate.isAfter(profile.overrideToDate())) {
            schemeId = profile.schemeOverrideId();
        }
        InterestSchemeEntity entity = schemeRepository
                .findBySchemeIdAndEffectiveFromLessThanEqualOrderByVersionNoDesc(schemeId, calculationDate)
                .stream()
                .filter(candidate -> candidate.effectiveTo() == null || !calculationDate.isAfter(candidate.effectiveTo()))
                .findFirst()
                .orElseThrow(() -> new DomainException(
                        "SCHEME_NOT_FOUND",
                        "No active scheme for account " + profile.accountId(),
                        HttpStatus.UNPROCESSABLE_ENTITY));
        List<TierDefinition> tiers = tierRepository
                .findBySchemeIdAndVersionNoOrderByTierIndex(entity.schemeId(), entity.versionNo())
                .stream()
                .map(this::toDomainTier)
                .toList();
        SchemeDefinition definition = new SchemeDefinition(
                entity.schemeId(),
                entity.calcMode(),
                entity.tierMethod(),
                entity.dayOption(),
                entity.baseRateCode(),
                entity.fixedRate(),
                entity.marginMultiplier(),
                entity.marginAdditive(),
                tiers);
        return new ResolvedScheme(entity, definition);
    }

    private TierDefinition toDomainTier(InterestTierEntity entity) {
        return new TierDefinition(
                entity.tierIndex(),
                entity.trbLower(),
                entity.trbUpper(),
                entity.balanceLower(),
                entity.balanceUpper(),
                entity.baseRate(),
                entity.marginMultiplier(),
                entity.marginAdditive(),
                entity.pctVariance(),
                entity.spread(),
                entity.bonusSpread(),
                entity.minRate(),
                entity.maxRate());
    }

    public record ResolvedScheme(InterestSchemeEntity entity, SchemeDefinition definition) {

        public ResolvedScheme withFixedRate(BigDecimal fixedRate) {
            SchemeDefinition updated = new SchemeDefinition(
                    definition.schemeId(),
                    definition.calcMode(),
                    definition.tierMethod(),
                    definition.dayOption(),
                    definition.baseRateCode(),
                    fixedRate,
                    definition.marginMultiplier(),
                    definition.marginAdditive(),
                    definition.tiers());
            return new ResolvedScheme(entity, updated);
        }
    }
}
