package com.schoolmate.paymentsystem.schoolfees.entity;

import com.schoolmate.academicmanagement.setup.entity.SchoolClass;
import com.schoolmate.academicmanagement.setup.entity.Term;
import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** A fee amount owed by every student in a class for a given term, e.g. "Tuition". */
@Getter
@Setter
@Entity
@Table(name = "fee_structures")
public class FeeStructure extends TenantAwareBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY)
    private Term term;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private BigDecimal amount;
}
