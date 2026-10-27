package com.schoolmate.schoolmanagement.onboarding.repository;

import com.schoolmate.schoolmanagement.onboarding.entity.School;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SchoolRepository extends JpaRepository<School, UUID> {
    Optional<School> findBySubdomain(String subdomain);

    boolean existsBySubdomain(String subdomain);

    Optional<School> findByPaystackCustomerCode(String paystackCustomerCode);
}
