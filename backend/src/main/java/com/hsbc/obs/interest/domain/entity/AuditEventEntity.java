package com.hsbc.obs.interest.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "AUDIT_EVENT")
public class AuditEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "EVENT_ID")
    private UUID eventId;

    @Column(name = "ACTION", nullable = false, length = 50)
    private String action;

    @Column(name = "ACTOR", nullable = false, length = 50)
    private String actor;

    @Column(name = "ENTITY_KEY", nullable = false, length = 100)
    private String entityKey;

    @Lob
    @Column(name = "DETAILS", nullable = false)
    private String details;

    @Column(name = "EVENT_TIMESTAMP", nullable = false)
    private Instant eventTimestamp;

    protected AuditEventEntity() {
    }

    public AuditEventEntity(String action, String actor, String entityKey, String details, Instant eventTimestamp) {
        this.action = action;
        this.actor = actor;
        this.entityKey = entityKey;
        this.details = details;
        this.eventTimestamp = eventTimestamp;
    }

    public UUID eventId() { return eventId; }
    public String action() { return action; }
    public String actor() { return actor; }
    public String entityKey() { return entityKey; }
    public String details() { return details; }
    public Instant eventTimestamp() { return eventTimestamp; }
}
