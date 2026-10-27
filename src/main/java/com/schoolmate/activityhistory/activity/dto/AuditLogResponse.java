package com.schoolmate.activityhistory.activity.dto;

import com.schoolmate.activityhistory.activity.entity.AuditLog;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(UUID id, UUID userId, String action, String entityType, UUID entityId,
                                String details, Instant createdAt) {

    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getUserId(), log.getAction(), log.getEntityType(),
                log.getEntityId(), log.getDetails(), log.getCreatedAt());
    }
}
