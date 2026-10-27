package com.schoolmate.activityhistory.activity.entity;

import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "audit_logs")
public class AuditLog extends TenantAwareBaseEntity {

    private UUID userId;

    @Column(nullable = false)
    private String action;

    private String entityType;

    private UUID entityId;

    @Column(length = 1000)
    private String details;
}
