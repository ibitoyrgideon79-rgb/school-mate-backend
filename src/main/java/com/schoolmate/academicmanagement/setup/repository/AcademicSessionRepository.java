package com.schoolmate.academicmanagement.setup.repository;

import com.schoolmate.academicmanagement.setup.entity.AcademicSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicSessionRepository extends JpaRepository<AcademicSession, UUID> {
    List<AcademicSession> findAllBySchoolId(UUID schoolId);

    Optional<AcademicSession> findByIdAndSchoolId(UUID id, UUID schoolId);
}
