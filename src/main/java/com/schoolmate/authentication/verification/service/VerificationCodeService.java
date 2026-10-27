package com.schoolmate.authentication.verification.service;

import com.schoolmate.authentication.user.entity.UserAccountEntity;
import com.schoolmate.authentication.verification.entity.VerificationCodeEntity;
import com.schoolmate.authentication.verification.enums.VerificationPurpose;
import com.schoolmate.authentication.verification.repository.VerificationCodeRepository;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.notificationsystem.delivery.event.EmailVerificationRequestedEvent;
import com.schoolmate.notificationsystem.delivery.event.PasswordResetRequestedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;

/** Issues and verifies the 6-digit OTPs used for email verification and password reset. */
@Service
public class VerificationCodeService {

    private static final int CODE_EXPIRY_MINUTES = 15;

    private final VerificationCodeRepository verificationCodeRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final SecureRandom secureRandom = new SecureRandom();

    public VerificationCodeService(VerificationCodeRepository verificationCodeRepository,
                                    ApplicationEventPublisher eventPublisher) {
        this.verificationCodeRepository = verificationCodeRepository;
        this.eventPublisher = eventPublisher;
    }

    public void issueEmailVerification(UserAccountEntity user) {
        String code = generateAndStore(user.getId(), VerificationPurpose.EMAIL_VERIFICATION);
        eventPublisher.publishEvent(new EmailVerificationRequestedEvent(user.getEmail(), user.getFullName(), code));
    }

    public void issuePasswordReset(UserAccountEntity user) {
        String code = generateAndStore(user.getId(), VerificationPurpose.PASSWORD_RESET);
        eventPublisher.publishEvent(new PasswordResetRequestedEvent(user.getEmail(), user.getFullName(), code));
    }

    /** Throws if the code is wrong, expired, or already used. Marks it used on success. */
    public void verify(UserAccountEntity user, VerificationPurpose purpose, String rawCode) {
        List<VerificationCodeEntity> candidates = verificationCodeRepository
                .findAllByUserIdAndPurposeAndUsedFalse(user.getId(), purpose);

        String hash = hash(rawCode);
        VerificationCodeEntity match = candidates.stream()
                .filter(c -> c.getCodeHash().equals(hash))
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("Invalid or expired code"));

        if (match.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("Invalid or expired code");
        }

        match.setUsed(true);
        verificationCodeRepository.save(match);
    }

    private String generateAndStore(java.util.UUID userId, VerificationPurpose purpose) {
        verificationCodeRepository.invalidateAllForUser(userId, purpose);

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));

        VerificationCodeEntity entity = new VerificationCodeEntity();
        entity.setUserId(userId);
        entity.setPurpose(purpose);
        entity.setCodeHash(hash(code));
        entity.setExpiresAt(Instant.now().plus(CODE_EXPIRY_MINUTES, ChronoUnit.MINUTES));
        verificationCodeRepository.save(entity);

        return code;
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
