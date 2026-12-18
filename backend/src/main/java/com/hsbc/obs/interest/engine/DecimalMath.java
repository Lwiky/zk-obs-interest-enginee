package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public final class DecimalMath {

    public static final int FACTOR_SCALE = 14;
    public static final int STORED_SCALE = 5;
    public static final MathContext CALCULATION_CONTEXT = new MathContext(40, RoundingMode.HALF_EVEN);

    private DecimalMath() {
    }

    public static BigDecimal truncate(BigDecimal value, int scale) {
        return value.setScale(scale, RoundingMode.DOWN);
    }

    public static BigDecimal dailyFactor(BigDecimal annualRate, int daysInYear) {
        return truncate(annualRate.divide(BigDecimal.valueOf(daysInYear), CALCULATION_CONTEXT), FACTOR_SCALE);
    }

    public static BigDecimal compoundFactor(BigDecimal dailyFactor, int days) {
        if (days <= 0) {
            return BigDecimal.ZERO.setScale(FACTOR_SCALE, RoundingMode.UNNECESSARY);
        }
        return truncate(
                BigDecimal.ONE.add(dailyFactor).pow(days, CALCULATION_CONTEXT).subtract(BigDecimal.ONE),
                FACTOR_SCALE);
    }

    public static BigDecimal stored(BigDecimal rawAmount) {
        return truncate(rawAmount, STORED_SCALE);
    }

    public static BigDecimal display(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal displayFee(BigDecimal signedAccrual) {
        return signedAccrual.abs().setScale(2, RoundingMode.HALF_UP);
    }
}
