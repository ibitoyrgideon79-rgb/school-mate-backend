package com.schoolmate.schoolmanagement.onboarding.entity;

import com.schoolmate.systemservices.shared.BaseEntity;
import com.schoolmate.schoolmanagement.onboarding.enums.SubscriptionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "schools")
public class School extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String subdomain;

    private String address;

    private String phone;

    private String email;

    private boolean active = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionStatus subscriptionStatus = SubscriptionStatus.TRIALING;

    private Instant trialEndsAt;

    private Instant currentPeriodEnd;

    private String paystackCustomerCode;

    private String paystackSubscriptionCode;
}
