package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.AuditEventEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEventEntity, UUID> {
}
