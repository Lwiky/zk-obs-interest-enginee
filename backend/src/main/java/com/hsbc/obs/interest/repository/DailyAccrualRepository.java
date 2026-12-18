package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.DailyAccrualEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyAccrualRepository extends JpaRepository<DailyAccrualEntity, UUID> {

    Optional<DailyAccrualEntity> findByIdempotencyKey(String idempotencyKey);

    List<DailyAccrualEntity> findByAccountIdOrderByAccrualDate(String accountId);
}
