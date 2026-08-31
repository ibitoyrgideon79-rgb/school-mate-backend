package com.schoolmate.academic.entity;

import com.schoolmate.common.BaseEntity;
import com.schoolmate.common.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** e.g. "2025/2026" academic year. */
@Getter
@Setter
@Entity
@Table(name = "academic_sessions")
public class AcademicSession extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

    @Column(nullable = false)
    private String label;

    private boolean current = false;
}
