package com.schoolmate.attendancesystem.student.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public record MarkAttendanceRequest(@NotNull LocalDate date, @NotEmpty List<AttendanceEntry> entries) {
}
