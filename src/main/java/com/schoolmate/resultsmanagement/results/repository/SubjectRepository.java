package com.schoolmate.resultsmanagement.results.repository;

import com.schoolmate.resultsmanagement.results.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    List<Subject> findAllBySchoolId(UUID schoolId);

    Optional<Subject> findByIdAndSchoolId(UUID id, UUID schoolId);
}
