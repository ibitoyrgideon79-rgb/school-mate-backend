package com.schoolmate.academicmanagement.setup.entity;

import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** e.g. "JSS 1 Blue" -> arm "Blue" of a {@link SchoolClass}. */
@Getter
@Setter
@Entity
@Table(name = "class_arms")
public class ClassArm extends TenantAwareBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    private SchoolClass schoolClass;

    @Column(nullable = false)
    private String name;
}
