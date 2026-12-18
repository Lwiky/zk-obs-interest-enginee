package com.hsbc.obs.interest.api.dto;

import java.time.LocalDate;

public record SchemeResponse(
        String schemeId,
        String schemeName,
        String calcMode,
        String tierMethod,
        String dayOption,
        String baseRateCode,
        LocalDate effectiveFrom,
        LocalDate effectiveTo) {
}
