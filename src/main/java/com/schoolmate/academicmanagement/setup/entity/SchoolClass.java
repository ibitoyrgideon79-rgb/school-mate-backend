package com.schoolmate.academicmanagement.setup.entity;

import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** e.g. "JSS 1", "Primary 4". */
@Getter
@Setter
@Entity
@Table(name = "school_classes")
public class SchoolClass extends TenantAwareBaseEntity {

    @Column(nullable = false)
    private String name;

    private int level;
}
