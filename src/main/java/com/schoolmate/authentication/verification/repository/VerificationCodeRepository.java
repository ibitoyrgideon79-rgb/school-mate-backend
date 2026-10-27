package com.schoolmate.authentication.verification.repository;

import com.schoolmate.authentication.verification.entity.VerificationCodeEntity;
import com.schoolmate.authentication.verification.enums.VerificationPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public interface VerificationCodeRepository extends JpaRepository<VerificationCodeEntity, UUID> {
    List<VerificationCodeEntity> findAllByUserIdAndPurposeAndUsedFalse(UUID userId, VerificationPurpose purpose);

    /** Invalidates any earlier unused codes when a new one is issued, so only the latest one ever works. */
    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("update VerificationCodeEntity c set c.used = true where c.userId = :userId and c.purpose = :purpose and c.used = false")
    void invalidateAllForUser(UUID userId, VerificationPurpose purpose);
}
