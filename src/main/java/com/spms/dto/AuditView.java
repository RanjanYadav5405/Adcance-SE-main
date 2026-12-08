package com.spms.dto;

import com.spms.model.AuditLogEntry;

import java.time.Instant;

public record AuditView(Long id, Long actorUserId, String action, String targetType, Long targetId, Instant occurredAt) {

    public static AuditView from(AuditLogEntry e) {
        return new AuditView(e.getId(), e.getActorUserId(), e.getAction(), e.getTargetType(), e.getTargetId(), e.getOccurredAt());
    }
}
