package com.schoolmate.academicmanagement.setup.controller;

import com.schoolmate.academicmanagement.setup.dto.*;
import com.schoolmate.academicmanagement.setup.service.AcademicService;
import com.schoolmate.systemservices.shared.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/academic")
public class AcademicController {

    private final AcademicService academicService;

    public AcademicController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping("/sessions")
    public ApiResponse<List<SessionResponse>> listSessions() {
        return ApiResponse.ok(academicService.listSessions());
    }

    @PostMapping("/sessions")
    public ApiResponse<SessionResponse> createSession(@Valid @RequestBody SessionRequest request) {
        return ApiResponse.ok(academicService.createSession(request));
    }

    @GetMapping("/terms")
    public ApiResponse<List<TermResponse>> listTerms() {
        return ApiResponse.ok(academicService.listTerms());
    }

    @PostMapping("/terms")
    public ApiResponse<TermResponse> createTerm(@Valid @RequestBody TermRequest request) {
        return ApiResponse.ok(academicService.createTerm(request));
    }

    @GetMapping("/classes")
    public ApiResponse<List<ClassResponse>> listClasses() {
        return ApiResponse.ok(academicService.listClasses());
    }

    @PostMapping("/classes")
    public ApiResponse<ClassResponse> createClass(@Valid @RequestBody ClassRequest request) {
        return ApiResponse.ok(academicService.createClass(request));
    }

    @GetMapping("/classes/{classId}/arms")
    public ApiResponse<List<ArmResponse>> listArms(@PathVariable UUID classId) {
        return ApiResponse.ok(academicService.listArms(classId));
    }

    @PostMapping("/arms")
    public ApiResponse<ArmResponse> createArm(@Valid @RequestBody ArmRequest request) {
        return ApiResponse.ok(academicService.createArm(request));
    }
}
