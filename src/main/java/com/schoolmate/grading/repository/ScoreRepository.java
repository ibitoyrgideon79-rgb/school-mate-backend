package com.schoolmate.grading.repository;

import com.schoolmate.grading.entity.Score;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScoreRepository extends JpaRepository<Score, UUID> {
    List<Score> findAllByStudentIdAndTermId(UUID studentId, UUID termId);

    Optional<Score> findByStudentIdAndSubjectIdAndTermId(UUID studentId, UUID subjectId, UUID termId);
}
