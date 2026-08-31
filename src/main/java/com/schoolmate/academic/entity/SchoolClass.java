package com.schoolmate.academic.entity;

import com.schoolmate.common.BaseEntity;
import com.schoolmate.common.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** e.g. "JSS 1", "Primary 4". */
@Getter
@Setter
@Entity
@Table(name = "school_classes")
public class SchoolClass extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

    @Column(nullable = false)
    private String name;

    private int level;
}
