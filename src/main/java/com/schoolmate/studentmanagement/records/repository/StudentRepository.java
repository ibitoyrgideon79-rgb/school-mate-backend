package com.schoolmate.studentmanagement.records.repository;

import com.schoolmate.studentmanagement.records.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentRepository extends JpaRepository<Student, UUID> {
    List<Student> findAllBySchoolId(UUID schoolId);

    Optional<Student> findByIdAndSchoolId(UUID id, UUID schoolId);

    long countBySchoolId(UUID schoolId);

    /**
     * Fetch-joins classArm and its schoolClass in one query instead of N+1 lazy loads — every
     * row in StudentResponse.from() reads both to build the "className" field, so without this
     * a page of 20 students would otherwise trigger up to ~40 extra queries. Safe to paginate:
     * these are all @ManyToOne joins, so no row multiplication like a to-many fetch would cause.
     */
    @Query(value = """
            select s from Student s
            left join fetch s.classArm ca
            left join fetch ca.schoolClass
            where s.schoolId = :schoolId
            """,
            countQuery = "select count(s) from Student s where s.schoolId = :schoolId")
    Page<Student> searchBySchoolId(@Param("schoolId") UUID schoolId, Pageable pageable);

    List<Student> findAllBySchoolIdAndClassArmId(UUID schoolId, UUID classArmId);

    boolean existsBySchoolIdAndAdmissionNumber(UUID schoolId, String admissionNumber);
}
