package com.hsbc.obs.interest.engine;

import com.hsbc.obs.interest.domain.ReconciliationStatus;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class ReconciliationCalculator {

    public ReconciliationProof prove(
            BigDecimal openingAccrual,
            BigDecimal dailyAccruals,
            BigDecimal adjustments,
            BigDecimal capitalizedAmount) {
        BigDecimal closing = openingAccrual
                .add(dailyAccruals)
                .add(adjustments)
                .subtract(capitalizedAmount);
        ReconciliationStatus status = closing.abs().compareTo(new BigDecimal("0.00001")) <= 0
                ? ReconciliationStatus.BALANCED
                : ReconciliationStatus.MISMATCH;
        return new ReconciliationProof(
                openingAccrual,
                dailyAccruals,
                adjustments,
                capitalizedAmount,
                DecimalMath.stored(closing),
                status);
    }

    public record ReconciliationProof(
            BigDecimal openingAccrual,
            BigDecimal dailyAccruals,
            BigDecimal adjustments,
            BigDecimal capitalizedAmount,
            BigDecimal closingAccrual,
            ReconciliationStatus status) {
    }
}
