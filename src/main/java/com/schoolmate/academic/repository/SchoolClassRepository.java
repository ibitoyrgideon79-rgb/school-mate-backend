package com.schoolmate.academic.repository;

import com.schoolmate.academic.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, UUID> {
    List<SchoolClass> findAllBySchoolIdOrderByLevel(UUID schoolId);

    long countBySchoolId(UUID schoolId);
}
