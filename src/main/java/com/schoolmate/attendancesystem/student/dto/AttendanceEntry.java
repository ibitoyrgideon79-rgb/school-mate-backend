package com.schoolmate.attendancesystem.student.dto;

import com.schoolmate.attendancesystem.student.enums.AttendanceStatus;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AttendanceEntry(@NotNull UUID studentId, @NotNull AttendanceStatus status, String remarks) {
}
