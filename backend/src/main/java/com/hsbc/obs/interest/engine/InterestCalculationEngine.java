package com.hsbc.obs.interest.engine;

import com.hsbc.obs.interest.domain.CalculationInput;
import com.hsbc.obs.interest.domain.CalculationResult;
import com.hsbc.obs.interest.domain.CalcMode;
import com.hsbc.obs.interest.domain.DayOption;
import com.hsbc.obs.interest.domain.InterestType;
import com.hsbc.obs.interest.domain.IntervalBreakdown;
import com.hsbc.obs.interest.domain.IntervalChange;
import com.hsbc.obs.interest.domain.ReconciliationStatus;
import com.hsbc.obs.interest.domain.SchemeDefinition;
import com.hsbc.obs.interest.domain.TierDefinition;
import com.hsbc.obs.interest.domain.TierMethod;
import com.hsbc.obs.interest.domain.TierSliceResult;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class InterestCalculationEngine {

    private final TierService tierService;
    private final RateResolutionService rateResolutionService;
    private final DayCountService dayCountService;

    public InterestCalculationEngine(
            TierService tierService,
            RateResolutionService rateResolutionService,
            DayCountService dayCountService) {
        this.tierService = tierService;
        this.rateResolutionService = rateResolutionService;
        this.dayCountService = dayCountService;
    }

    public CalculationResult calculate(CalculationInput input) {
        if (input.calculationDate().isAfter(input.nextProcessingDate())
                || input.calculationDate().isEqual(input.nextProcessingDate())) {
            throw new DomainException("VALIDATION_ERROR", "nextProcessingDate must be after calculationDate", HttpStatus.BAD_REQUEST);
        }
        tierService.validate(input.scheme().tiers());
        int denominator = dayCountService.denominator(input.scheme().dayOption(), input.calculationDate());
        int elapsedDays = dayCountService.elapsedDays(
                input.scheme().dayOption(), input.calculationDate(), input.nextProcessingDate());

        if (input.dayEndLedgerBalance().signum() < 0) {
            return routedNegativeBalance(input, denominator, elapsedDays);
        }

        List<Segment> segments = segments(input);
        BigDecimal rawTotal = BigDecimal.ZERO;
        List<TierSliceResult> firstSlices = List.of();
        List<IntervalBreakdown> breakdowns = new ArrayList<>();
        SegmentComputation first = null;
        boolean negativeRateSeen = false;

        for (Segment segment : segments) {
            SegmentComputation computation = computeSegment(input, segment);
            if (first == null) {
                first = computation;
                firstSlices = computation.slices();
            }
            rawTotal = rawTotal.add(computation.rawAmount());
            if (computation.appliedRate().signum() < 0) {
                negativeRateSeen = true;
            }
            breakdowns.add(new IntervalBreakdown(
                    segment.start(),
                    segment.end().minusDays(1),
                    segment.days(),
                    computation.appliedRate(),
                    DecimalMath.stored(computation.rawAmount())));
        }

        SegmentComputation effectiveFirst = first == null
                ? zeroComputation()
                : first;
        BigDecimal stored = DecimalMath.stored(rawTotal);
        InterestType type = stored.signum() > 0
                ? InterestType.CREDIT
                : negativeRateSeen || stored.signum() < 0 ? InterestType.NCI : InterestType.NONE;
        BigDecimal display = type == InterestType.NCI
                ? DecimalMath.displayFee(stored)
                : DecimalMath.display(stored);

        return new CalculationResult(
                input.scheme().schemeId(),
                input.scheme().dayOption(),
                denominator,
                elapsedDays,
                input.scheme().tierMethod(),
                input.scheme().calcMode(),
                effectiveFirst.appliedRate(),
                effectiveFirst.factor(),
                rawTotal,
                stored,
                display,
                type,
                ReconciliationStatus.BALANCED,
                firstSlices,
                List.copyOf(breakdowns),
                null);
    }

    private CalculationResult routedNegativeBalance(CalculationInput input, int denominator, int elapsedDays) {
        BigDecimal zero = BigDecimal.ZERO;
        return new CalculationResult(
                input.scheme().schemeId(),
                input.scheme().dayOption(),
                denominator,
                elapsedDays,
                input.scheme().tierMethod(),
                input.scheme().calcMode(),
                zero,
                DecimalMath.dailyFactor(zero, denominator),
                zero,
                DecimalMath.stored(zero),
                DecimalMath.display(zero),
                InterestType.NONE,
                ReconciliationStatus.NOT_APPLICABLE,
                List.of(),
                List.of(),
                "UNAUTHORIZED_OVERDRAFT_DETECTED");
    }

    private List<Segment> segments(CalculationInput input) {
        Set<LocalDate> boundaries = new LinkedHashSet<>();
        boundaries.add(input.calculationDate());
        input.intervalChanges().stream()
                .map(IntervalChange::effectiveDate)
                .filter(date -> date.isAfter(input.calculationDate()) && date.isBefore(input.nextProcessingDate()))
                .sorted(Comparator.naturalOrder())
                .forEach(boundaries::add);
        boundaries.add(input.nextProcessingDate());
        List<LocalDate> points = List.copyOf(boundaries);
        List<Segment> result = new ArrayList<>();
        BigDecimal balance = input.dayEndLedgerBalance();
        BigDecimal rateOverride = null;
        List<IntervalChange> changes = input.intervalChanges().stream()
                .sorted(Comparator.comparing(IntervalChange::effectiveDate))
                .toList();

        for (int i = 0; i < points.size() - 1; i++) {
            LocalDate start = points.get(i);
            LocalDate end = points.get(i + 1);
            for (IntervalChange change : changes) {
                if (change.effectiveDate().equals(start)) {
                    if (change.balance() != null) {
                        balance = change.balance();
                    }
                    if (change.annualRate() != null) {
                        rateOverride = change.annualRate();
                    }
                }
            }
            int days = dayCountService.elapsedDays(input.scheme().dayOption(), start, end);
            result.add(new Segment(start, end, days, balance, rateOverride));
        }
        return result;
    }

    private SegmentComputation computeSegment(CalculationInput input, Segment segment) {
        SchemeDefinition scheme = input.scheme();
        int denominator = dayCountService.denominator(scheme.dayOption(), segment.start());
        BigDecimal basis = scheme.calcMode() == CalcMode.COMPOUND
                ? segment.balance().add(input.openingAccruedInterest())
                : segment.balance();

        if (scheme.tierMethod() == TierMethod.STRAIGHT) {
            TierDefinition located = tierService.locateTier(
                    scheme.tiers(), input.totalRelationshipBalance(), segment.balance());
            BigDecimal rate = segment.rateOverride() != null
                    ? segment.rateOverride()
                    : rateResolutionService.resolve(scheme, located);
            if (input.nciExemption() && rate.signum() < 0) {
                rate = BigDecimal.ZERO;
            }
            BigDecimal factor = DecimalMath.dailyFactor(rate, denominator);
            BigDecimal raw = amount(segment.balance(), rate, factor, segment.days(), scheme);
            return new SegmentComputation(
                    rate,
                    factor,
                    raw,
                    List.of(new TierSliceResult(
                            located.tierIndex(),
                            located.balanceLower(),
                            located.balanceUpper(),
                            segment.balance(),
                            rate,
                            factor,
                            DecimalMath.stored(raw))));
        }

        List<TierService.TierSliceDefinition> sliceDefinitions = tierService.slices(
                scheme.tiers(), input.totalRelationshipBalance(), basis);
        List<TierSliceResult> slices = new ArrayList<>();
        BigDecimal raw = BigDecimal.ZERO;
        BigDecimal responseRate = BigDecimal.ZERO;
        BigDecimal responseFactor = BigDecimal.ZERO.setScale(DecimalMath.FACTOR_SCALE, RoundingMode.UNNECESSARY);
        for (TierService.TierSliceDefinition slice : sliceDefinitions) {
            BigDecimal rate = segment.rateOverride() != null
                    ? segment.rateOverride()
                    : rateResolutionService.resolve(scheme, slice.tier());
            if (input.nciExemption() && rate.signum() < 0) {
                rate = BigDecimal.ZERO;
            }
            BigDecimal factor = DecimalMath.dailyFactor(rate, denominator);
            BigDecimal sliceRaw = amount(slice.balance(), rate, factor, segment.days(), scheme);
            raw = raw.add(sliceRaw);
            responseRate = rate;
            responseFactor = factor;
            slices.add(new TierSliceResult(
                    slice.tier().tierIndex(),
                    slice.lowerBound(),
                    slice.upperBound(),
                    slice.balance(),
                    rate,
                    factor,
                    DecimalMath.stored(sliceRaw)));
        }
        return new SegmentComputation(responseRate, responseFactor, raw, slices);
    }

    private BigDecimal amount(BigDecimal balance, BigDecimal rate, BigDecimal factor, int days, SchemeDefinition scheme) {
        if (scheme.calcMode() == CalcMode.COMPOUND) {
            return balance.multiply(DecimalMath.compoundFactor(factor, days), DecimalMath.CALCULATION_CONTEXT);
        }
        if (scheme.dayOption() == DayOption.A && days == 30) {
            return balance.multiply(rate)
                    .multiply(BigDecimal.valueOf(30))
                    .divide(BigDecimal.valueOf(360), DecimalMath.CALCULATION_CONTEXT);
        }
        return balance.multiply(factor, DecimalMath.CALCULATION_CONTEXT).multiply(BigDecimal.valueOf(days));
    }

    private SegmentComputation zeroComputation() {
        BigDecimal zero = BigDecimal.ZERO;
        return new SegmentComputation(
                zero,
                zero.setScale(DecimalMath.FACTOR_SCALE, RoundingMode.UNNECESSARY),
                zero,
                List.of());
    }

    private record Segment(LocalDate start, LocalDate end, int days, BigDecimal balance, BigDecimal rateOverride) {
    }

    private record SegmentComputation(
            BigDecimal appliedRate,
            BigDecimal factor,
            BigDecimal rawAmount,
            List<TierSliceResult> slices) {
    }
}
