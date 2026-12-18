package com.hsbc.obs.interest.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AdjustmentRequest(
        @NotBlank @Size(max = 20) String accountId,
        @NotNull LocalDate valueDate,
        @NotNull LocalDate postingDate,
        @NotBlank @Pattern(regexp = "^-?\\d+(\\.\\d{1,2})?$") String balanceDelta,
        @NotBlank @Pattern(regexp = "^-?\\d+(\\.\\d{1,9})?$") String annualRate,
        @NotNull @Min(1) Integer elapsedDays,
        @NotBlank @Pattern(regexp = "^[ABCE]$") String dayCountMethod,
        @NotBlank @Size(max = 20) String reasonCode,
        @NotBlank @Size(max = 64) String idempotencyKey) {
}
