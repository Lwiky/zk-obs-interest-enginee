package com.hsbc.obs.interest.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record CalculationRequest(
        @NotBlank @Size(max = 20) String accountId,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$") String currency,
        @NotNull LocalDate calculationDate,
        @NotNull LocalDate nextProcessingDate,
        @NotBlank @Pattern(regexp = "^-?\\d+(\\.\\d{1,2})?$") String dayEndLedgerBalance,
        @NotBlank @Pattern(regexp = "^-?\\d+(\\.\\d{1,2})?$") String totalRelationshipBalance,
        @NotBlank @Pattern(regexp = "^-?\\d+(\\.\\d{1,5})?$") String openingAccruedInterest,
        boolean isStaff,
        boolean nciExemption,
        @Size(max = 10) String productCode,
        @Size(max = 10) String customerGroup,
        @Size(max = 64) String idempotencyKey,
        List<@Valid IntervalChangeRequest> intervalChanges) {

    public record IntervalChangeRequest(
            @NotNull LocalDate effectiveDate,
            @Pattern(regexp = "^-?\\d+(\\.\\d{1,9})?$") String annualRate,
            @Pattern(regexp = "^-?\\d+(\\.\\d{1,2})?$") String balance) {
    }
}
