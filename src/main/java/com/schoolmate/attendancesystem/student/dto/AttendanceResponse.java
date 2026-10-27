package com.schoolmate.attendancesystem.student.dto;

import com.schoolmate.attendancesystem.student.entity.AttendanceRecord;
import com.schoolmate.attendancesystem.student.enums.AttendanceStatus;

import java.time.LocalDate;
import java.util.UUID;

public record AttendanceResponse(UUID id, UUID studentId, String studentName, LocalDate date,
                                  AttendanceStatus status, String remarks) {

    public static AttendanceResponse from(AttendanceRecord record) {
        return new AttendanceResponse(
                record.getId(),
                record.getStudent().getId(),
                record.getStudent().getFullName(),
                record.getDate(),
                record.getStatus(),
                record.getRemarks()
        );
    }
}
