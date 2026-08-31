package com.schoolmate.school.controller;

import com.schoolmate.auth.dto.AuthResponse;
import com.schoolmate.common.ApiResponse;
import com.schoolmate.school.dto.SchoolRegisterRequest;
import com.schoolmate.school.dto.SchoolResponse;
import com.schoolmate.school.service.SchoolService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/schools")
public class SchoolController {

    private final SchoolService schoolService;

    public SchoolController(SchoolService schoolService) {
        this.schoolService = schoolService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody SchoolRegisterRequest request) {
        return ApiResponse.ok(schoolService.register(request));
    }

    @GetMapping("/me")
    public ApiResponse<SchoolResponse> current() {
        return ApiResponse.ok(schoolService.getCurrent());
    }
}
