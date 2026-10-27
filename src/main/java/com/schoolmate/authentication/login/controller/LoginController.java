package com.schoolmate.authentication.login.controller;

import com.schoolmate.authentication.login.dto.LoginRequestDto;
import com.schoolmate.authentication.login.dto.LoginResponseDto;
import com.schoolmate.authentication.login.service.LoginService;
import com.schoolmate.authentication.session.dto.SessionTokenRequestDto;
import com.schoolmate.authentication.verification.dto.AccountEmailRequestDto;
import com.schoolmate.authentication.verification.dto.EmailVerificationRequestDto;
import com.schoolmate.authentication.verification.dto.PasswordResetRequestDto;
import com.schoolmate.systemservices.shared.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class LoginController {

    private final LoginService loginService;

    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        return ApiResponse.ok(loginService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<LoginResponseDto> refresh(@Valid @RequestBody SessionTokenRequestDto request) {
        return ApiResponse.ok(loginService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody SessionTokenRequestDto request) {
        loginService.logout(request.refreshToken());
        return ApiResponse.ok(null);
    }

    @PostMapping("/verify-email")
    public ApiResponse<LoginResponseDto> verifyEmail(@Valid @RequestBody EmailVerificationRequestDto request) {
        return ApiResponse.ok(loginService.verifyEmail(request));
    }

    @PostMapping("/resend-verification")
    public ApiResponse<Void> resendVerification(@Valid @RequestBody AccountEmailRequestDto request) {
        loginService.resendVerification(request);
        return ApiResponse.ok("If that account needs verifying, a new code has been sent.", null);
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody AccountEmailRequestDto request) {
        loginService.forgotPassword(request);
        return ApiResponse.ok("If that email is registered, a reset code has been sent.", null);
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody PasswordResetRequestDto request) {
        loginService.resetPassword(request);
        return ApiResponse.ok("Password updated — you can now log in.", null);
    }
}
