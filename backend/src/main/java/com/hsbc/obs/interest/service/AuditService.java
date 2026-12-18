package com.hsbc.obs.interest.service;

import com.hsbc.obs.interest.domain.entity.AuditEventEntity;
import com.hsbc.obs.interest.repository.AuditEventRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    public void record(String action, String actor, String entityKey, String details) {
        repository.save(new AuditEventEntity(
                action,
                actor == null || actor.isBlank() ? "system" : actor,
                entityKey,
                details,
                Instant.now()));
    }
}
