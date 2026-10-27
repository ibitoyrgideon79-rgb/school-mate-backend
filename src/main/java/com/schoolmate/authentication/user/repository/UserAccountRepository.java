package com.schoolmate.authentication.user.repository;

import com.schoolmate.authentication.user.entity.UserAccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccountEntity, UUID> {
    Optional<UserAccountEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    List<UserAccountEntity> findAllBySchoolId(UUID schoolId);
}
