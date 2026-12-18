package com.hsbc.obs.interest.engine;

import com.hsbc.obs.interest.domain.TierDefinition;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class TierService {

    private static final BigDecimal CENT = new BigDecimal("0.01");

    public TierDefinition locateTier(List<TierDefinition> tiers, BigDecimal trb, BigDecimal balance) {
        validate(tiers);
        return tiers.stream()
                .filter(tier -> contains(trb, tier.trbLower(), tier.trbUpper()))
                .filter(tier -> contains(balance, tier.balanceLower(), tier.balanceUpper()))
                .findFirst()
                .orElseThrow(() -> new DomainException(
                        "TIER_CONFIG_INVALID",
                        "No tier matches the relationship and account balance",
                        HttpStatus.UNPROCESSABLE_ENTITY));
    }

    public List<TierDefinition> multiStepTiers(List<TierDefinition> tiers, BigDecimal trb) {
        validate(tiers);
        return tiers.stream()
                .filter(tier -> contains(trb, tier.trbLower(), tier.trbUpper()))
                .sorted(Comparator.comparing(TierDefinition::balanceLower))
                .toList();
    }

    public List<TierSliceDefinition> slices(List<TierDefinition> tiers, BigDecimal trb, BigDecimal balance) {
        List<TierDefinition> candidates = multiStepTiers(tiers, trb);
        List<TierSliceDefinition> result = new ArrayList<>();
        if (balance.signum() <= 0 || candidates.isEmpty()) {
            return result;
        }
        BigDecimal cumulativeLower = candidates.getFirst().balanceLower();
        for (TierDefinition tier : candidates) {
            if (balance.compareTo(cumulativeLower) <= 0) {
                break;
            }
            BigDecimal upper = tier.balanceUpper().min(balance);
            BigDecimal amount = upper.subtract(cumulativeLower);
            if (amount.signum() > 0) {
                result.add(new TierSliceDefinition(tier, cumulativeLower, upper, amount));
            }
            cumulativeLower = tier.balanceUpper();
        }
        return result;
    }

    public void validate(List<TierDefinition> tiers) {
        if (tiers.isEmpty()) {
            throw new DomainException("TIER_CONFIG_INVALID", "Scheme has no tier matrix", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        List<Range> trbRanges = uniqueRanges(tiers.stream().map(t -> new Range(t.trbLower(), t.trbUpper())).toList());
        List<Range> balanceRanges = uniqueRanges(tiers.stream().map(t -> new Range(t.balanceLower(), t.balanceUpper())).toList());
        validateRanges(trbRanges, "TRB");
        validateRanges(balanceRanges, "Balance");
        if (trbRanges.size() > 10 || balanceRanges.size() > 10) {
            throw new DomainException("TIER_CONFIG_INVALID", "Tier matrix exceeds 10 tiers per dimension", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        for (TierDefinition tier : tiers) {
            if (tier.minRate() != null && tier.maxRate() != null && tier.minRate().compareTo(tier.maxRate()) > 0) {
                throw new DomainException("TIER_CONFIG_INVALID", "Minimum rate floor cannot exceed maximum cap", HttpStatus.UNPROCESSABLE_ENTITY);
            }
        }
    }

    private boolean contains(BigDecimal value, BigDecimal lower, BigDecimal upper) {
        return value.compareTo(lower) >= 0 && value.compareTo(upper) <= 0;
    }

    private List<Range> uniqueRanges(List<Range> ranges) {
        return new ArrayList<>(new LinkedHashMap<Range, Range>() {{ ranges.forEach(r -> put(r, r)); }}.values());
    }

    private void validateRanges(List<Range> ranges, String label) {
        List<Range> sorted = ranges.stream().sorted(Comparator.comparing(Range::lower)).toList();
        if (sorted.isEmpty()) {
            throw new DomainException("TIER_CONFIG_INVALID", label + " tier matrix is empty", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        BigDecimal expectedLower = sorted.getFirst().lower();
        for (Range range : sorted) {
            if (range.lower().compareTo(expectedLower) < 0 || range.upper().compareTo(range.lower()) < 0) {
                throw new DomainException("TIER_CONFIG_INVALID", label + " tier boundaries overlap or are invalid", HttpStatus.UNPROCESSABLE_ENTITY);
            }
            if (range.lower().compareTo(expectedLower) > 0) {
                throw new DomainException("TIER_CONFIG_INVALID", label + " tier boundaries contain a gap", HttpStatus.UNPROCESSABLE_ENTITY);
            }
            expectedLower = range.upper().add(CENT);
        }
    }

    public record TierSliceDefinition(TierDefinition tier, BigDecimal lowerBound, BigDecimal upperBound, BigDecimal balance) {
    }

    private record Range(BigDecimal lower, BigDecimal upper) {
    }
}
