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

/** e.g. "JSS 1 Blue" -> arm "Blue" of a {@link SchoolClass}. */
@Getter
@Setter
@Entity
@Table(name = "class_arms")
public class ClassArm extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

    @ManyToOne(fetch = FetchType.LAZY)
    private SchoolClass schoolClass;

    @Column(nullable = false)
    private String name;
}
