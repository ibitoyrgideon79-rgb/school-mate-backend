package com.schoolmate.fee.entity;

import com.schoolmate.academic.entity.SchoolClass;
import com.schoolmate.academic.entity.Term;
import com.schoolmate.common.BaseEntity;
import com.schoolmate.common.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** A fee amount owed by every student in a class for a given term, e.g. "Tuition". */
@Getter
@Setter
@Entity
@Table(name = "fee_structures")
public class FeeStructure extends BaseEntity implements TenantScoped {

    @Column(nullable = false)
    private UUID schoolId;

    @ManyToOne(fetch = FetchType.LAZY)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY)
    private Term term;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private BigDecimal amount;
}
