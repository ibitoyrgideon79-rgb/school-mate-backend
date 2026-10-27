package com.schoolmate.attendancesystem.student.repository;

import com.schoolmate.attendancesystem.student.entity.AttendanceRecord;
import com.schoolmate.attendancesystem.student.enums.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, UUID> {
    List<AttendanceRecord> findAllBySchoolIdAndStudentClassArmIdAndDate(UUID schoolId, UUID classArmId, LocalDate date);

    /** Grows every school day for years — always paginated, never loaded in full. */
    Page<AttendanceRecord> findAllBySchoolIdAndStudentIdOrderByDateDesc(UUID schoolId, UUID studentId, Pageable pageable);

    Optional<AttendanceRecord> findBySchoolIdAndStudentIdAndDate(UUID schoolId, UUID studentId, LocalDate date);

    long countBySchoolIdAndDateAndStatus(UUID schoolId, LocalDate date, AttendanceStatus status);
}
