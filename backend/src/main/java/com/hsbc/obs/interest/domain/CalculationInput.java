package com.hsbc.obs.interest.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record CalculationInput(
        String accountId,
        String currency,
        LocalDate calculationDate,
        LocalDate nextProcessingDate,
        BigDecimal dayEndLedgerBalance,
        BigDecimal totalRelationshipBalance,
        BigDecimal openingAccruedInterest,
        boolean staff,
        boolean nciExemption,
        SchemeDefinition scheme,
        List<IntervalChange> intervalChanges) {

    public CalculationInput {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(calculationDate, "calculationDate");
        Objects.requireNonNull(nextProcessingDate, "nextProcessingDate");
        Objects.requireNonNull(dayEndLedgerBalance, "dayEndLedgerBalance");
        Objects.requireNonNull(totalRelationshipBalance, "totalRelationshipBalance");
        Objects.requireNonNull(openingAccruedInterest, "openingAccruedInterest");
        Objects.requireNonNull(scheme, "scheme");
        intervalChanges = intervalChanges == null ? List.of() : List.copyOf(intervalChanges);
    }
}
