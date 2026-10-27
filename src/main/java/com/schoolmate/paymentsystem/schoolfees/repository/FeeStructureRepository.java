package com.schoolmate.paymentsystem.schoolfees.repository;

import com.schoolmate.paymentsystem.schoolfees.entity.FeeStructure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, UUID> {
    List<FeeStructure> findAllBySchoolId(UUID schoolId);

    Optional<FeeStructure> findByIdAndSchoolId(UUID id, UUID schoolId);

    List<FeeStructure> findAllBySchoolIdAndSchoolClassIdAndTermId(UUID schoolId, UUID schoolClassId, UUID termId);
}
