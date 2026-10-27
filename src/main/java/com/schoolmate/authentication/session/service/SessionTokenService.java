package com.schoolmate.authentication.session.service;

import com.schoolmate.authentication.session.entity.RefreshTokenEntity;
import com.schoolmate.authentication.session.repository.RefreshTokenRepository;
import com.schoolmate.systemservices.shared.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/** Issues, rotates and revokes refresh tokens. Raw tokens are only ever handed to the client — the DB stores just a hash. */
@Service
public class SessionTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final int expiryDays;

    public SessionTokenService(RefreshTokenRepository refreshTokenRepository,
                                @Value("${app.jwt.refresh-expiry-days}") int expiryDays) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.expiryDays = expiryDays;
    }

    /**
     * Issues a fresh refresh token and revokes every other active session for this user first —
     * only one device stays logged in at a time. Each rotation renews the expiry window, so a
     * session that's actively used never truly expires; one left idle for {@code expiryDays}
     * lapses naturally.
     */
    public String issue(UUID userId) {
        refreshTokenRepository.revokeAllForUser(userId);

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        RefreshTokenEntity token = new RefreshTokenEntity();
        token.setUserId(userId);
        token.setTokenHash(hash(raw));
        token.setExpiresAt(Instant.now().plus(expiryDays, ChronoUnit.DAYS));
        refreshTokenRepository.save(token);

        return raw;
    }

    /** Validates a raw refresh token, revokes it (rotation), and returns the user it belonged to. */
    public UUID validateAndConsume(String raw) {
        RefreshTokenEntity token = refreshTokenRepository.findByTokenHash(hash(raw))
                .orElseThrow(() -> ApiException.unauthorized("Invalid refresh token"));

        if (token.isRevoked() || token.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("Refresh token expired or already used — please log in again");
        }

        token.setRevoked(true);
        refreshTokenRepository.save(token);
        return token.getUserId();
    }

    public void revoke(String raw) {
        refreshTokenRepository.findByTokenHash(hash(raw)).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    /** Kills every active session for a user — used after a password reset, so a stolen old session dies with it. */
    public void revokeAllSessions(UUID userId) {
        refreshTokenRepository.revokeAllForUser(userId);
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
