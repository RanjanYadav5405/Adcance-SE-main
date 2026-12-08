package com.spms.model;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Append-only audit record (NFR08, OWASP A09 Security Logging and Alerting Failures).
 * Written by AuditTrailObserver; there are no update methods.
 */
@Entity
@Table(name = "audit_log")
public class AuditLogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long id;

    /** Null when the actor is the system (for example the expiry scheduler). */
    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(name = "target_type", nullable = false, length = 40)
    private String targetType;

    @Column(name = "target_id")
    private Long targetId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditLogEntry() {
        // JPA only
    }

    public AuditLogEntry(Long actorUserId, String action, String targetType, Long targetId, Instant occurredAt) {
        this.actorUserId = actorUserId;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.occurredAt = occurredAt;
    }

    public Long getId() { return id; }
    public Long getActorUserId() { return actorUserId; }
    public String getAction() { return action; }
    public String getTargetType() { return targetType; }
    public Long getTargetId() { return targetId; }
    public Instant getOccurredAt() { return occurredAt; }
}
