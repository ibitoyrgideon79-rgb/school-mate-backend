package com.schoolmate.academicmanagement.setup.entity;

import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** e.g. "2025/2026" academic year. */
@Getter
@Setter
@Entity
@Table(name = "academic_sessions")
public class AcademicSession extends TenantAwareBaseEntity {

    @Column(nullable = false)
    private String label;

    private boolean current = false;
}
