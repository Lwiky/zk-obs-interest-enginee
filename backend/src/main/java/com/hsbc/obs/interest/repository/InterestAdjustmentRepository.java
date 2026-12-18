package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.InterestAdjustmentEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterestAdjustmentRepository extends JpaRepository<InterestAdjustmentEntity, UUID> {

    Optional<InterestAdjustmentEntity> findByIdempotencyKey(String idempotencyKey);

    List<InterestAdjustmentEntity> findByAccountId(String accountId);
}
