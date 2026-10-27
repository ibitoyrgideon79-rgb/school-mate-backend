package com.schoolmate.attendancesystem.student.controller;

import com.schoolmate.attendancesystem.student.dto.AttendanceResponse;
import com.schoolmate.attendancesystem.student.dto.MarkAttendanceRequest;
import com.schoolmate.attendancesystem.student.service.AttendanceService;
import com.schoolmate.systemservices.shared.ApiResponse;
import com.schoolmate.systemservices.shared.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping
    public ApiResponse<List<AttendanceResponse>> mark(@Valid @RequestBody MarkAttendanceRequest request) {
        return ApiResponse.ok(attendanceService.markForClass(request));
    }

    @GetMapping("/class/{classArmId}")
    public ApiResponse<List<AttendanceResponse>> listForClass(
            @PathVariable UUID classArmId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.ok(attendanceService.listForClass(classArmId, date));
    }

    @GetMapping("/student/{studentId}")
    public ApiResponse<PagedResponse<AttendanceResponse>> listForStudent(
            @PathVariable UUID studentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return ApiResponse.ok(attendanceService.listForStudent(studentId, page, size));
    }
}
