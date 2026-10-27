package com.schoolmate.academicmanagement.setup.repository;

import com.schoolmate.academicmanagement.setup.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, UUID> {
    List<SchoolClass> findAllBySchoolIdOrderByLevel(UUID schoolId);

    Optional<SchoolClass> findByIdAndSchoolId(UUID id, UUID schoolId);

    long countBySchoolId(UUID schoolId);
}
