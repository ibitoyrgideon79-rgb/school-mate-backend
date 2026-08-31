package com.schoolmate.academic.repository;

import com.schoolmate.academic.entity.ClassArm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClassArmRepository extends JpaRepository<ClassArm, UUID> {
    List<ClassArm> findAllBySchoolClassId(UUID schoolClassId);

    Optional<ClassArm> findBySchoolIdAndSchoolClassNameAndName(UUID schoolId, String schoolClassName, String name);
}
