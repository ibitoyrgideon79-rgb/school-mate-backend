package com.schoolmate.attendance.dto;

import com.schoolmate.attendance.entity.AttendanceRecord;
import com.schoolmate.attendance.enums.AttendanceStatus;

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
