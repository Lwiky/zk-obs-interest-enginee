package com.hsbc.obs.interest.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CapitalizationRequest(
        @NotBlank @Size(max = 20) String accountId,
        @NotNull LocalDate periodStart,
        @NotNull LocalDate periodEnd,
        @NotBlank @Size(max = 64) String idempotencyKey) {
}
