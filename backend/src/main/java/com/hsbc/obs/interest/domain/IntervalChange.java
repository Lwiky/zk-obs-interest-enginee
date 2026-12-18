package com.hsbc.obs.interest.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record IntervalChange(LocalDate effectiveDate, BigDecimal annualRate, BigDecimal balance) {
}
