package com.schoolmate.resultsmanagement.results.repository;

import com.schoolmate.resultsmanagement.results.entity.Score;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScoreRepository extends JpaRepository<Score, UUID> {
    List<Score> findAllBySchoolIdAndStudentIdAndTermId(UUID schoolId, UUID studentId, UUID termId);

    Optional<Score> findBySchoolIdAndStudentIdAndSubjectIdAndTermId(UUID schoolId, UUID studentId, UUID subjectId, UUID termId);
}
