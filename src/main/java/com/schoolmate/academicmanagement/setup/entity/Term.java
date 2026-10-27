package com.schoolmate.academicmanagement.setup.entity;

import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** First, Second or Third term within an {@link AcademicSession}. */
@Getter
@Setter
@Entity
@Table(name = "terms")
public class Term extends TenantAwareBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    private AcademicSession session;

    @Column(nullable = false)
    private String label;

    private boolean current = false;
}
