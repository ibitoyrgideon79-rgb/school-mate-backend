package com.schoolmate.attendance.repository;

import com.schoolmate.attendance.entity.AttendanceRecord;
import com.schoolmate.attendance.enums.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, UUID> {
    List<AttendanceRecord> findAllByStudentClassArmIdAndDate(UUID classArmId, LocalDate date);

    /** Grows every school day for years — always paginated, never loaded in full. */
    Page<AttendanceRecord> findAllByStudentIdOrderByDateDesc(UUID studentId, Pageable pageable);

    Optional<AttendanceRecord> findByStudentIdAndDate(UUID studentId, LocalDate date);

    long countBySchoolIdAndDateAndStatus(UUID schoolId, LocalDate date, AttendanceStatus status);
}
