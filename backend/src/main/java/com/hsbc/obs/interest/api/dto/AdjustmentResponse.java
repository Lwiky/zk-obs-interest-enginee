package com.hsbc.obs.interest.api.dto;

public record AdjustmentResponse(
        String adjustmentId,
        String accountId,
        String originalAccrual,
        String revisedAccrual,
        String deltaAmount,
        boolean duplicateReplay) {
}
