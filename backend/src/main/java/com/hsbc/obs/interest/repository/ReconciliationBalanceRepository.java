package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.ReconciliationBalanceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationBalanceRepository extends JpaRepository<ReconciliationBalanceEntity, String> {
}
