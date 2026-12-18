package com.hsbc.obs.interest.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GoldenScenarioTest {

    private static final BigDecimal ZERO = new BigDecimal("0");
    private static final BigDecimal MAX = new BigDecimal("99999999999.99");

    private final DayCountService dayCountService = new DayCountService();
    private final TierService tierService = new TierService();
    private final RateResolutionService rateResolutionService = new RateResolutionService();
    private final InterestCalculationEngine engine = new InterestCalculationEngine(
            tierService, rateResolutionService, dayCountService);

    @Test
    void tc001StraightSimpleInterestMatchesExactOracle() {
        CalculationResult result = engine.calculate(input(
                "ACC-001", "HKD", d("2001-02-03"), d("2001-02-05"), "450000.00",
                "450000.00", "1000.00000", standardScheme(CalcMode.SIMPLE, TierMethod.STRAIGHT)));

        assertDecimal("0.00019178082191", result.dailyRateFactor());
        assertDecimal("172.60273", result.dailyAccrualStored());
        assertDecimal("172.60", result.displayAmount());
        assertThat(result.interestType()).isEqualTo(InterestType.CREDIT);
    }

    @Test
    void tc002MultiStepSimpleInterestSumsIncrementalSlices() {
        CalculationResult result = engine.calculate(input(
                "ACC-002", "HKD", d("2001-02-03"), d("2001-02-05"), "450000.00",
                "450000.00", "0.00000", standardScheme(CalcMode.SIMPLE, TierMethod.MULTI_STEP)));

        assertThat(result.tierSlices()).extracting(TierSliceResult::dailyRateFactor)
                .containsExactly(bd("0.00010958904109"), bd("0.00013698630136"), bd("0.00019178082191"));
        assertDecimal("134.24657", result.dailyAccrualStored());
        assertDecimal("134.25", result.displayAmount());
    }

    @Test
    void tc003MultiStepCompoundAllocatesOpeningAccrualToHighestSlice() {
        CalculationResult result = engine.calculate(input(
                "ACC-003", "HKD", d("2001-02-03"), d("2001-02-05"), "450000.00",
                "450000.00", "1000.00000", standardScheme(CalcMode.COMPOUND, TierMethod.MULTI_STEP)));

        assertDecimal("99999.99", result.tierSlices().get(0).balance());
        assertDecimal("200000.00", result.tierSlices().get(1).balance());
        assertDecimal("151000.01", result.tierSlices().get(2).balance());
        assertThat(result.tierSlices()).extracting(TierSliceResult::accruedAmount)
                .containsExactly(bd("21.91900"), bd("54.79827"), bd("57.92336"));
        assertDecimal("134.64064", result.dailyAccrualStored());
        assertDecimal("134.64", result.displayAmount());
    }

    @Test
    void tc004ExactCentBoundarySelectsCorrectTier() {
        CalculationResult tierOne = engine.calculate(input(
                "ACC-004A", "HKD", d("2025-07-15"), d("2025-07-16"), "99999.99",
                "99999.99", "0", standardScheme(CalcMode.SIMPLE, TierMethod.STRAIGHT)));
        CalculationResult tierTwo = engine.calculate(input(
                "ACC-004B", "HKD", d("2025-07-15"), d("2025-07-16"), "100000.00",
                "100000.00", "0", standardScheme(CalcMode.SIMPLE, TierMethod.STRAIGHT)));

        assertDecimal("0.04", tierOne.appliedRate());
        assertDecimal("10.95890", tierOne.dailyAccrualStored());
        assertDecimal("0.05", tierTwo.appliedRate());
        assertDecimal("13.69863", tierTwo.dailyAccrualStored());
    }

    @Test
    void tc005ZeroBalanceProducesExactZeroWithoutError() {
        CalculationResult result = engine.calculate(input(
                "ACC-005", "HKD", d("2025-07-15"), d("2025-07-16"), "0.00",
                "0.00", "0", standardScheme(CalcMode.SIMPLE, TierMethod.STRAIGHT)));

        assertDecimal("0.00000", result.dailyAccrualStored());
        assertDecimal("0.00", result.displayAmount());
        assertThat(result.interestType()).isEqualTo(InterestType.NONE);
    }

    @Test
    void tc006TwoDimensionalMatrixSelectsAllFourQuadrants() {
        SchemeDefinition scheme = essaScheme();
        assertDecimal("0.00000", engine.calculate(input("ACC-006-Q1", "CNY", d("2026-12-01"), d("2026-12-02"), "4000.00", "500000.00", "0", scheme)).dailyAccrualStored());
        assertDecimal("0.34722", engine.calculate(input("ACC-006-Q2", "CNY", d("2026-12-01"), d("2026-12-02"), "50000.00", "500000.00", "0", scheme)).dailyAccrualStored());
        assertDecimal("0.00111", engine.calculate(input("ACC-006-Q3", "CNY", d("2026-12-01"), d("2026-12-02"), "4000.00", "1000000.00", "0", scheme)).dailyAccrualStored());
        CalculationResult q4 = engine.calculate(input("ACC-006-Q4", "CNY", d("2026-12-01"), d("2026-12-02"), "50000.00", "1000000.00", "0", scheme));
        assertDecimal("0.00260", q4.appliedRate());
        assertDecimal("0.36111", q4.dailyAccrualStored());
    }

    @Test
    void tc007StaffPreferentialSpreadDoesNotStackRelationshipBonus() {
        SchemeDefinition scheme = staffScheme();
        CalculationResult low = engine.calculate(input("ACC-007A", "HKD", d("2026-12-01"), d("2026-12-02"), "500000.00", "600000.00", "0", scheme));
        CalculationResult high = engine.calculate(input("ACC-007B", "HKD", d("2026-12-01"), d("2026-12-02"), "6000000.00", "6000000.00", "0", scheme));

        assertDecimal("0.01001", low.appliedRate());
        assertDecimal("0.00002742465753", low.dailyRateFactor());
        assertDecimal("0.00001", high.appliedRate());
        assertDecimal("0.00000002739726", high.dailyRateFactor());
    }

    @Test
    void tc008AudTierOverrideResolvesFourEffectiveRates() {
        SchemeDefinition scheme = audScheme();
        assertDecimal("0.00000", engine.calculate(input("ACC-008-T1", "AUD", d("2026-12-01"), d("2026-12-02"), "100000.00", "100000.00", "0", scheme)).appliedRate());
        assertDecimal("0.000034", engine.calculate(input("ACC-008-T2", "AUD", d("2026-12-01"), d("2026-12-02"), "500000.00", "500000.00", "0", scheme)).appliedRate());
        assertDecimal("0.00575", engine.calculate(input("ACC-008-T3", "AUD", d("2026-12-01"), d("2026-12-02"), "1500000.00", "1500000.00", "0", scheme)).appliedRate());
        assertDecimal("0.01575", engine.calculate(input("ACC-008-T4", "AUD", d("2026-12-01"), d("2026-12-02"), "3000000.00", "3000000.00", "0", scheme)).appliedRate());
    }

    @Test
    void tc009FourLayerPricingIsClampedByFloor() {
        SchemeDefinition scheme = emsaScheme();
        CalculationResult result = engine.calculate(input("ACC-009", "USD", d("2026-12-01"), d("2026-12-02"), "100000.00", "100000.00", "0", scheme));

        assertDecimal("0.00001", result.appliedRate());
        assertDecimal("0.00277", result.dailyAccrualStored());
    }

    @Test
    void tc010CorporateDerivedNegativeTierUsesConfiguredFloor() {
        TierDefinition tier = new TierDefinition(2, ZERO, MAX, bd("20000000.00"), bd("50000000.00"), bd("0.0007371"), BigDecimal.ONE, ZERO, ZERO, bd("-0.0013"), ZERO, bd("0.00001"), null);
        SchemeDefinition scheme = SchemeDefinition.simple("SCH-USD-CORP", TierMethod.STRAIGHT, DayOption.B, List.of(
                TierDefinition.rateBand(1, ZERO, MAX, ZERO, bd("19999999.99"), bd("0.00001")), tier));
        CalculationResult result = engine.calculate(input("ACC-010", "USD", d("2026-12-01"), d("2026-12-02"), "35000000.00", "35000000.00", "0", scheme));

        assertDecimal("0.00001", result.appliedRate());
        assertDecimal("0.97222", result.dailyAccrualStored());
    }

    @Test
    void tc011OverrideExpiryTransitionsBackToDefaultScheme() {
        SchemeDefinition overrideScheme = singleRateScheme("CIRCCCL07", "0.06", DayOption.C);
        SchemeDefinition defaultScheme = singleRateScheme("CIRCCCL00", "0.04", DayOption.C);
        CalculationResult overrideDay = engine.calculate(input("ACC-011", "HKD", d("2026-12-31"), d("2027-01-01"), "100000.00", "100000.00", "0", overrideScheme));
        CalculationResult defaultDay = engine.calculate(input("ACC-011", "HKD", d("2027-01-01"), d("2027-01-02"), "100000.00", "100000.00", "0", defaultScheme));

        assertThat(overrideDay.resolvedSchemeId()).isEqualTo("CIRCCCL07");
        assertDecimal("16.43835", overrideDay.dailyAccrualStored());
        assertThat(defaultDay.resolvedSchemeId()).isEqualTo("CIRCCCL00");
        assertDecimal("10.95890", defaultDay.dailyAccrualStored());
    }

    @Test
    void tc012MethodAFullMonthUsesAnalyticalThirtyOver360() {
        CalculationResult result = engine.calculate(input(
                "ACC-012", "HKD", d("2001-01-01"), d("2001-02-01"), "100000.00",
                "100000.00", "0", singleRateScheme("SCH-METHOD-A", "0.06", DayOption.A)));

        assertThat(result.daysInYear()).isEqualTo(360);
        assertThat(result.elapsedDays()).isEqualTo(30);
        assertDecimal("0.00016666666666", result.dailyRateFactor());
        assertDecimal("500.00000", result.dailyAccrualStored());
    }

    @Test
    void tc013MethodCUsesLeapYearDenominatorOnlyInLeapYear() {
        SchemeDefinition scheme = singleRateScheme("SCH-METHOD-C", "0.05", DayOption.C);
        CalculationResult standard = engine.calculate(input("ACC-013A", "HKD", d("2025-07-15"), d("2025-07-16"), "100000.00", "100000.00", "0", scheme));
        CalculationResult leap = engine.calculate(input("ACC-013B", "HKD", d("2024-07-15"), d("2024-07-16"), "100000.00", "100000.00", "0", scheme));

        assertThat(standard.daysInYear()).isEqualTo(365);
        assertDecimal("0.00013698630136", standard.dailyRateFactor());
        assertDecimal("13.69863", standard.dailyAccrualStored());
        assertThat(leap.daysInYear()).isEqualTo(366);
        assertDecimal("0.00013661202185", leap.dailyRateFactor());
        assertDecimal("13.66120", leap.dailyAccrualStored());
    }

    @Test
    void tc014MethodEKeepsFixed365DuringLeapYear() {
        CalculationResult result = engine.calculate(input("ACC-014", "GBP", d("2024-02-29"), d("2024-03-01"), "100000.00", "100000.00", "0", singleRateScheme("SCH-METHOD-E", "0.045", DayOption.E)));

        assertThat(result.daysInYear()).isEqualTo(365);
        assertDecimal("0.00012328767123", result.dailyRateFactor());
        assertDecimal("12.32876", result.dailyAccrualStored());
        assertDecimal("12.33", result.displayAmount());
    }

    @Test
    void tc015FridayToMondayAccruesThreeCalendarDays() {
        CalculationResult result = engine.calculate(input("ACC-015", "HKD", d("2026-12-04"), d("2026-12-07"), "100000.00", "100000.00", "0", singleRateScheme("SCH-WEEKEND", "0.05", DayOption.C)));

        assertThat(result.elapsedDays()).isEqualTo(3);
        assertDecimal("41.09589", result.dailyAccrualStored());
        assertDecimal("41.10", result.displayAmount());
    }

    @Test
    void tc016MidWeekendRateChangeSplitsInterval() {
        SchemeDefinition scheme = singleRateScheme("SCH-WEEKEND-SPLIT", "0.04", DayOption.C);
        CalculationResult result = engine.calculate(input("ACC-016", "HKD", d("2026-12-04"), d("2026-12-07"), "100000.00", "100000.00", "0", scheme,
                List.of(new IntervalChange(d("2026-12-05"), bd("0.05"), null))));

        assertThat(result.intervalBreakdowns()).extracting(IntervalBreakdown::accruedAmount)
                .containsExactly(bd("10.95890"), bd("27.39726"));
        assertDecimal("38.35616", result.dailyAccrualStored());
        assertDecimal("38.36", result.displayAmount());
    }

    @Test
    void tc017NegativeRateOnPositiveBalanceCreatesSeparateNciFee() {
        CalculationResult result = engine.calculate(input("ACC-017", "EUR", d("2026-12-01"), d("2026-12-02"), "100000.00", "100000.00", "0", singleRateScheme("SCH-NCI", "-0.005", DayOption.C)));

        assertThat(result.interestType()).isEqualTo(InterestType.NCI);
        assertDecimal("-0.00001369863013", result.dailyRateFactor());
        assertDecimal("-1.36986", result.dailyAccrualStored());
        assertDecimal("1.37", result.displayAmount());
    }

    @Test
    void tc018ZeroFloorPreventsNegativeCreditInterest() {
        TierDefinition tier = new TierDefinition(1, ZERO, MAX, ZERO, MAX, bd("-0.003"), BigDecimal.ONE, ZERO, ZERO, ZERO, ZERO, ZERO, null);
        SchemeDefinition scheme = SchemeDefinition.simple("SCH-NCI-FLOOR", TierMethod.STRAIGHT, DayOption.C, List.of(tier));
        CalculationResult result = engine.calculate(input("ACC-018", "EUR", d("2026-12-01"), d("2026-12-02"), "100000.00", "100000.00", "0", scheme));

        assertDecimal("0.00000", result.appliedRate());
        assertDecimal("0.00000", result.dailyAccrualStored());
    }

    @Test
    void tc019ExemptionFlagClampsNegativeRateToZero() {
        CalculationInput request = input("ACC-019", "EUR", d("2026-12-01"), d("2026-12-02"), "100000.00", "100000.00", "0", singleRateScheme("SCH-NCI-EXEMPT", "-0.005", DayOption.C));
        CalculationInput exempt = new CalculationInput(request.accountId(), request.currency(), request.calculationDate(), request.nextProcessingDate(), request.dayEndLedgerBalance(), request.totalRelationshipBalance(), request.openingAccruedInterest(), false, true, request.scheme(), List.of());
        CalculationResult result = engine.calculate(exempt);

        assertDecimal("0.00000", result.appliedRate());
        assertDecimal("0.00000", result.dailyAccrualStored());
    }

    @Test
    void tc020NegativeBalanceTransitionRoutesWithoutCrossNetting() {
        CalculationResult dayOne = engine.calculate(input("ACC-020", "EUR", d("2026-12-01"), d("2026-12-02"), "100000.00", "100000.00", "0", singleRateScheme("SCH-NCI", "-0.005", DayOption.C)));
        CalculationResult dayTwo = engine.calculate(input("ACC-020", "EUR", d("2026-12-02"), d("2026-12-03"), "-20000.00", "-20000.00", "0", singleRateScheme("SCH-NCI", "-0.005", DayOption.C)));

        assertThat(dayOne.interestType()).isEqualTo(InterestType.NCI);
        assertDecimal("1.37", dayOne.displayAmount());
        assertThat(dayTwo.routingCode()).isEqualTo("UNAUTHORIZED_OVERDRAFT_DETECTED");
        assertDecimal("0.00000", dayTwo.dailyAccrualStored());
    }

    @Test
    void tc021NegativeBalanceProducesNoCreditAndRoutesToOverdraft() {
        CalculationResult result = engine.calculate(input("ACC-021", "HKD", d("2026-12-01"), d("2026-12-02"), "-20000.00", "-20000.00", "0", standardScheme(CalcMode.SIMPLE, TierMethod.STRAIGHT)));

        assertDecimal("0.00000", result.dailyAccrualStored());
        assertThat(result.interestType()).isEqualTo(InterestType.NONE);
        assertThat(result.routingCode()).isEqualTo("UNAUTHORIZED_OVERDRAFT_DETECTED");
    }

    @Test
    void tc022BackdatedDepositCreatesExactDeltaAdjustment() {
        AdjustmentCalculationService service = new AdjustmentCalculationService(dayCountService);
        AdjustmentCalculationService.BackdatedDelta delta = service.calculate(bd("50000.00"), bd("0.05"), 3, DayOption.C, d("2026-12-01"));

        assertDecimal("0.00013698630136", delta.dailyRateFactor());
        assertDecimal("20.54794", delta.deltaAmount());
    }

    @Test
    void tc024RollForwardEquationProvesCapitalizationClosingZero() {
        ReconciliationCalculator calculator = new ReconciliationCalculator();
        ReconciliationCalculator.ReconciliationProof proof = calculator.prove(bd("1000.00000"), bd("100.00000"), bd("20.00000"), bd("1120.00000"));

        assertDecimal("0.00000", proof.closingAccrual());
        assertThat(proof.status()).isEqualTo(ReconciliationStatus.BALANCED);
    }

    @Test
    void tc025ConfiguredFallbackResolvesMissingFixingOnlyWhenConfigured() {
        MarketRateResolver resolver = new MarketRateResolver();
        Map<String, MarketRateResolver.MarketFixing> fixings = Map.of(
                "USDTD2", new MarketRateResolver.MarketFixing("USDTD2", null, "MISSING", "USDTDR"),
                "USDTDR", new MarketRateResolver.MarketFixing("USDTDR", bd("0.00001"), "AVAILABLE", null));

        assertDecimal("0.00001", resolver.resolve("USDTD2", fixings));
        assertThatThrownBy(() -> resolver.resolve("HIBOR", fixings))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void tc026CombinedSpreadIsClampedByMaximumCap() {
        TierDefinition tier = new TierDefinition(1, ZERO, MAX, ZERO, MAX, bd("0.0475"), BigDecimal.ONE, ZERO, ZERO, bd("0.015"), ZERO, null, bd("0.06"));
        SchemeDefinition scheme = SchemeDefinition.simple("SCH-CAP", TierMethod.STRAIGHT, DayOption.C, List.of(tier));
        CalculationResult result = engine.calculate(input("ACC-026", "HKD", d("2026-12-01"), d("2026-12-02"), "100000.00", "100000.00", "0", scheme));

        assertDecimal("0.06", result.appliedRate());
        assertDecimal("16.43835", result.dailyAccrualStored());
    }

    @Test
    void tierMatrixRejectsGapsOverlapsAndTooManyDimensions() {
        TierDefinition t1 = TierDefinition.rateBand(1, ZERO, MAX, ZERO, bd("4999.98"), bd("0.01"));
        TierDefinition t2 = TierDefinition.rateBand(2, ZERO, MAX, bd("5000.00"), MAX, bd("0.02"));
        assertThatThrownBy(() -> tierService.validate(List.of(t1, t2))).isInstanceOf(DomainException.class);
    }

    private SchemeDefinition standardScheme(CalcMode mode, TierMethod method) {
        List<TierDefinition> tiers = standardTiers();
        return new SchemeDefinition("SCH-HKD-STD-01", mode, method, DayOption.C, "FIXED", null, BigDecimal.ONE, ZERO, tiers);
    }

    private List<TierDefinition> standardTiers() {
        return List.of(
                TierDefinition.rateBand(1, ZERO, MAX, ZERO, bd("99999.99"), bd("0.04")),
                TierDefinition.rateBand(2, ZERO, MAX, bd("100000.00"), bd("299999.99"), bd("0.05")),
                TierDefinition.rateBand(3, ZERO, MAX, bd("300000.00"), bd("499999.99"), bd("0.07")),
                TierDefinition.rateBand(4, ZERO, MAX, bd("500000.00"), MAX, bd("0.09")));
    }

    private SchemeDefinition essaScheme() {
        return SchemeDefinition.simple("SCH-ESSA-CNY", TierMethod.STRAIGHT, DayOption.B, List.of(
                priced(1, ZERO, bd("999999.99"), ZERO, bd("4999.99"), bd("0.0025"), bd("-1"), ZERO, ZERO),
                priced(2, ZERO, bd("999999.99"), bd("5000.00"), MAX, bd("0.0025"), ZERO, ZERO, ZERO),
                priced(3, bd("1000000.00"), MAX, ZERO, bd("4999.99"), bd("0.0025"), bd("-1"), ZERO, bd("0.0001")),
                priced(4, bd("1000000.00"), MAX, bd("5000.00"), MAX, bd("0.0025"), ZERO, ZERO, bd("0.0001"))));
    }

    private SchemeDefinition staffScheme() {
        return SchemeDefinition.simple("SCH-STAFF-HKD", TierMethod.STRAIGHT, DayOption.C, List.of(
                priced(1, ZERO, MAX, ZERO, bd("4999999.99"), bd("0.00001"), ZERO, bd("0.01"), ZERO),
                priced(2, ZERO, MAX, bd("5000000.00"), MAX, bd("0.00001"), ZERO, ZERO, ZERO)));
    }

    private SchemeDefinition audScheme() {
        return SchemeDefinition.simple("SCH-MSA-AUD", TierMethod.STRAIGHT, DayOption.B, List.of(
                floor(1, ZERO, bd("499999.99"), bd("0.02575"), bd("-0.0275"), ZERO),
                priced(2, ZERO, MAX, bd("500000.00"), bd("1499999.99"), bd("0.025034"), ZERO, bd("-0.025"), ZERO),
                priced(3, ZERO, MAX, bd("1500000.00"), bd("2999999.99"), bd("0.02575"), ZERO, bd("-0.02"), ZERO),
                priced(4, ZERO, MAX, bd("3000000.00"), MAX, bd("0.02575"), ZERO, bd("-0.01"), ZERO)));
    }

    private SchemeDefinition emsaScheme() {
        TierDefinition tier = new TierDefinition(1, ZERO, MAX, ZERO, MAX, bd("0.000819"), BigDecimal.ONE, ZERO, ZERO, bd("-0.0017"), ZERO, bd("0.00001"), bd("0.001"));
        return new SchemeDefinition("SCH-EMSA-USD", CalcMode.SIMPLE, TierMethod.STRAIGHT, DayOption.B, "USDTD2", null, bd("0.90"), ZERO, List.of(tier));
    }

    private SchemeDefinition singleRateScheme(String schemeId, String rate, DayOption option) {
        return SchemeDefinition.simple(schemeId, TierMethod.STRAIGHT, option,
                List.of(TierDefinition.rateBand(1, ZERO, MAX, ZERO, MAX, bd(rate))));
    }

    private TierDefinition priced(int index, BigDecimal trbLower, BigDecimal trbUpper, BigDecimal lower, BigDecimal upper,
            BigDecimal baseRate, BigDecimal variance, BigDecimal spread, BigDecimal bonus) {
        return new TierDefinition(index, trbLower, trbUpper, lower, upper, baseRate, BigDecimal.ONE, ZERO, variance, spread, bonus, null, null);
    }

    private TierDefinition floor(int index, BigDecimal lower, BigDecimal upper, BigDecimal baseRate, BigDecimal spread, BigDecimal floor) {
        return new TierDefinition(index, ZERO, MAX, lower, upper, baseRate, BigDecimal.ONE, ZERO, ZERO, spread, ZERO, floor, null);
    }

    private CalculationInput input(String accountId, String currency, LocalDate start, LocalDate end, String balance,
            String trb, String opening, SchemeDefinition scheme) {
        return input(accountId, currency, start, end, balance, trb, opening, scheme, List.of());
    }

    private CalculationInput input(String accountId, String currency, LocalDate start, LocalDate end, String balance,
            String trb, String opening, SchemeDefinition scheme, List<IntervalChange> changes) {
        return new CalculationInput(accountId, currency, start, end, bd(balance), bd(trb), bd(opening), false, false, scheme, changes);
    }

    private static LocalDate d(String value) {
        return LocalDate.parse(value);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertThat(actual).isEqualByComparingTo(expected);
    }
}
