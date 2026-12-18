package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class MarketRateResolver {

    public BigDecimal resolve(String requiredCode, Map<String, MarketFixing> fixings) {
        MarketFixing fixing = fixings.get(requiredCode);
        if (fixing != null && "AVAILABLE".equals(fixing.status())) {
            return fixing.appliedRate();
        }
        if (fixing != null && fixing.fallbackRateCode() != null) {
            MarketFixing fallback = fixings.get(fixing.fallbackRateCode());
            if (fallback != null && "AVAILABLE".equals(fallback.status())) {
                return fallback.appliedRate();
            }
        }
        throw new DomainException(
                "MARKET_FIXING_MISSING",
                "Required market rate fixing is missing and no configured fallback is available",
                HttpStatus.UNPROCESSABLE_ENTITY);
    }

    public record MarketFixing(
            String rateCode,
            BigDecimal appliedRate,
            String status,
            String fallbackRateCode) {
    }
}
