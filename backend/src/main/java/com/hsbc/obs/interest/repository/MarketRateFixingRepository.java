package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.MarketRateFixingEntity;
import com.hsbc.obs.interest.domain.entity.MarketRateKey;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketRateFixingRepository extends JpaRepository<MarketRateFixingEntity, MarketRateKey> {

    Optional<MarketRateFixingEntity> findByRateCodeAndFixingDate(String rateCode, LocalDate fixingDate);

    List<MarketRateFixingEntity> findByRateCodeOrderByFixingDateDesc(String rateCode);

    List<MarketRateFixingEntity> findByFixingDate(LocalDate fixingDate);
}
