package com.hsbc.obs.interest.engine;

import com.hsbc.obs.interest.domain.SchemeDefinition;
import com.hsbc.obs.interest.domain.TierDefinition;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class RateResolutionService {

    public BigDecimal resolve(SchemeDefinition scheme, TierDefinition tier) {
        BigDecimal source = scheme.fixedRate() != null ? scheme.fixedRate() : tier.baseRate();
        BigDecimal base = source
                .multiply(scheme.marginMultiplier())
                .add(scheme.marginAdditive());
        BigDecimal tierBase = base
                .multiply(tier.marginMultiplier())
                .add(tier.marginAdditive());
        BigDecimal derived = tierBase
                .multiply(BigDecimal.ONE.add(tier.pctVariance()))
                .add(tier.spread())
                .add(tier.bonusSpread());
        if (tier.minRate() != null && derived.compareTo(tier.minRate()) < 0) {
            derived = tier.minRate();
        }
        if (tier.maxRate() != null && derived.compareTo(tier.maxRate()) > 0) {
            derived = tier.maxRate();
        }
        return derived;
    }
}
