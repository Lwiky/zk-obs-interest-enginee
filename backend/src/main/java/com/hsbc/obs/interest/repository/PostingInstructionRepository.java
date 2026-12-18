package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.PostingInstructionEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostingInstructionRepository extends JpaRepository<PostingInstructionEntity, UUID> {

    Optional<PostingInstructionEntity> findByIdempotencyKey(String idempotencyKey);
}
