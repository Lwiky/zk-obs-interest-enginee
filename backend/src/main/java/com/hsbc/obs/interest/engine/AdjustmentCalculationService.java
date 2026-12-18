package com.hsbc.obs.interest.engine;

import com.hsbc.obs.interest.domain.DayOption;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class AdjustmentCalculationService {

    private final DayCountService dayCountService;

    public AdjustmentCalculationService(DayCountService dayCountService) {
        this.dayCountService = dayCountService;
    }

    public BackdatedDelta calculate(
            BigDecimal balanceDelta,
            BigDecimal annualRate,
            int elapsedDays,
            DayOption dayOption,
            LocalDate valueDate) {
        int denominator = dayCountService.denominator(dayOption, valueDate);
        BigDecimal factor = DecimalMath.dailyFactor(annualRate, denominator);
        BigDecimal raw = balanceDelta.multiply(factor).multiply(BigDecimal.valueOf(elapsedDays));
        BigDecimal delta = DecimalMath.stored(raw);
        return new BackdatedDelta(BigDecimal.ZERO.setScale(DecimalMath.STORED_SCALE, java.math.RoundingMode.UNNECESSARY), delta, delta, factor);
    }

    public record BackdatedDelta(
            BigDecimal originalAccrual,
            BigDecimal revisedAccrual,
            BigDecimal deltaAmount,
            BigDecimal dailyRateFactor) {
    }
}
