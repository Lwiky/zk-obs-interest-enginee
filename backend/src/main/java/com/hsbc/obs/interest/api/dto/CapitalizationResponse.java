package com.hsbc.obs.interest.api.dto;

public record CapitalizationResponse(
        String accountId,
        String openingAccrual,
        String dailyAccruals,
        String adjustments,
        String capitalizedAmount,
        String closingAccrual,
        String reconciliationStatus,
        boolean duplicateReplay,
        String postingInstructionId) {
}
