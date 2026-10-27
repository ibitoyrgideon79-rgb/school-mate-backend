package com.schoolmate.academicmanagement.setup.repository;

import com.schoolmate.academicmanagement.setup.entity.Term;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TermRepository extends JpaRepository<Term, UUID> {
    List<Term> findAllBySchoolId(UUID schoolId);

    Optional<Term> findByIdAndSchoolId(UUID id, UUID schoolId);
}
