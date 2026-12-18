package com.hsbc.obs.interest.api.dto;

public record ReconciliationResponse(
        String accountId,
        String openingAccrual,
        String dailyAccruals,
        String adjustments,
        String capitalizedAmount,
        String closingAccrual,
        String reconciliationStatus) {
}
