package com.hsbc.obs.interest.domain.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

public class MarketRateKey implements Serializable {

    private String rateCode;
    private LocalDate fixingDate;

    public MarketRateKey() {
    }

    public MarketRateKey(String rateCode, LocalDate fixingDate) {
        this.rateCode = rateCode;
        this.fixingDate = fixingDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MarketRateKey other)) return false;
        return Objects.equals(rateCode, other.rateCode) && Objects.equals(fixingDate, other.fixingDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rateCode, fixingDate);
    }
}
