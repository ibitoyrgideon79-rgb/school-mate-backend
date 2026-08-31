package com.schoolmate.attendance.dto;

import com.schoolmate.attendance.enums.AttendanceStatus;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AttendanceEntry(@NotNull UUID studentId, @NotNull AttendanceStatus status, String remarks) {
}
