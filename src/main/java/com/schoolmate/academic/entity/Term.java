package com.schoolmate.academic.entity;

import com.schoolmate.common.BaseEntity;
import com.schoolmate.common.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** First, Second or Third term within an {@link AcademicSession}. */
@Getter
@Setter
@Entity
@Table(name = "terms")
public class Term extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

    @ManyToOne(fetch = FetchType.LAZY)
    private AcademicSession session;

    @Column(nullable = false)
    private String label;

    private boolean current = false;
}
