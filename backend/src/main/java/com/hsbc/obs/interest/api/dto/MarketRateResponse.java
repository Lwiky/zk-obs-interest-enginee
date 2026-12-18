package com.hsbc.obs.interest.api.dto;

import java.time.LocalDate;

public record MarketRateResponse(
        String rateCode,
        LocalDate fixingDate,
        String tenor,
        String appliedRate,
        String status,
        String fallbackRateCode) {
}
