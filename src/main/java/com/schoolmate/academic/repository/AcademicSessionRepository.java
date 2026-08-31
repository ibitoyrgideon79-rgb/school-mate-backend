package com.schoolmate.academic.repository;

import com.schoolmate.academic.entity.AcademicSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AcademicSessionRepository extends JpaRepository<AcademicSession, UUID> {
    List<AcademicSession> findAllBySchoolId(UUID schoolId);
}
