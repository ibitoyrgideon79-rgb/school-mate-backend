package com.schoolmate.paymentsystem.schoolfees.entity;

import com.schoolmate.systemservices.shared.TenantAwareBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable ledger record of an individual financial transaction / payment attempt.
 * Strict unique constraint on {@code reference} prevents double crediting and race conditions.
 */
@Getter
@Setter
@Entity
@Table(name = "payment_transactions", uniqueConstraints = @UniqueConstraint(columnNames = "reference"))
public class PaymentTransaction extends TenantAwareBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    private Invoice invoice;

    @Column(nullable = false, unique = true)
    private String reference;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private String status;

    private String gateway;

    private String channel;

    private String gatewayResponse;

    private Instant paidAt;
}
