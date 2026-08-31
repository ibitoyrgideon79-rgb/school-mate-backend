package com.schoolmate.grading.entity;

import com.schoolmate.common.BaseEntity;
import com.schoolmate.common.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "subjects")
public class Subject extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

    @Column(nullable = false)
    private String name;

    private String code;
}
