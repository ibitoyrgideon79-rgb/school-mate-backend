package com.schoolmate.academicmanagement.setup.repository;

import com.schoolmate.academicmanagement.setup.entity.ClassArm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClassArmRepository extends JpaRepository<ClassArm, UUID> {
    List<ClassArm> findAllBySchoolIdAndSchoolClassId(UUID schoolId, UUID schoolClassId);

    Optional<ClassArm> findByIdAndSchoolId(UUID id, UUID schoolId);

    Optional<ClassArm> findBySchoolIdAndSchoolClassNameAndName(UUID schoolId, String schoolClassName, String name);
}
