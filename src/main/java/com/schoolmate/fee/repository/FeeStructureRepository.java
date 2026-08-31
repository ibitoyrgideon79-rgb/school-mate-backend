package com.schoolmate.fee.repository;

import com.schoolmate.fee.entity.FeeStructure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, UUID> {
    List<FeeStructure> findAllBySchoolId(UUID schoolId);

    List<FeeStructure> findAllBySchoolClassIdAndTermId(UUID schoolClassId, UUID termId);
}
