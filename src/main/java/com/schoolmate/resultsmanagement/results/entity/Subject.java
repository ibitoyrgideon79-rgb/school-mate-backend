package com.schoolmate.resultsmanagement.results.entity;

import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "subjects")
public class Subject extends TenantAwareBaseEntity {

    @Column(nullable = false)
    private String name;

    private String code;
}
