package com.schoolmate.paymentsystem.schoolfees.entity;

import com.schoolmate.academicmanagement.setup.entity.Term;
import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import com.schoolmate.paymentsystem.schoolfees.enums.InvoiceStatus;
import com.schoolmate.studentmanagement.records.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "invoices")
public class Invoice extends TenantAwareBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    private Term term;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private BigDecimal amountDue;

    @Column(nullable = false)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvoiceStatus status = InvoiceStatus.PENDING;

    private String paystackReference;

    private String receiptNumber;

    private java.time.Instant paidAt;
}
