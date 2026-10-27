package com.schoolmate.authentication.verification.entity;

import com.schoolmate.authentication.verification.enums.VerificationPurpose;
import com.schoolmate.systemservices.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** A short-lived, single-use OTP e-mailed to a user — for email verification or password reset. */
@Getter
@Setter
@Entity
@Table(name = "verification_codes")
public class VerificationCodeEntity extends BaseEntity {

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String codeHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VerificationPurpose purpose;

    @Column(nullable = false)
    private Instant expiresAt;

    private boolean used = false;
}
