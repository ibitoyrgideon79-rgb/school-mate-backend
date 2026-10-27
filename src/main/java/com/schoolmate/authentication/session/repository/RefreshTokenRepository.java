package com.schoolmate.authentication.session.repository;

import com.schoolmate.authentication.session.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, UUID> {
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    /** Enforces one active session per user: a new login invalidates every other device's session. */
    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("update RefreshTokenEntity r set r.revoked = true where r.userId = :userId and r.revoked = false")
    void revokeAllForUser(UUID userId);
}
