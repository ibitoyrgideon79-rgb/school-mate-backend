package com.schoolmate.academic.repository;

import com.schoolmate.academic.entity.Term;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TermRepository extends JpaRepository<Term, UUID> {
    List<Term> findAllBySchoolId(UUID schoolId);
}
