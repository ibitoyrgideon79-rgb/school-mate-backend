package com.schoolmate.grading.repository;

import com.schoolmate.grading.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    List<Subject> findAllBySchoolId(UUID schoolId);
}
