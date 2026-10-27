package com.schoolmate.authentication.login.service;

import com.schoolmate.authentication.login.dto.LoginRequestDto;
import com.schoolmate.authentication.login.dto.LoginResponseDto;
import com.schoolmate.authentication.session.service.SessionTokenService;
import com.schoolmate.authentication.user.entity.UserAccountEntity;
import com.schoolmate.authentication.user.repository.UserAccountRepository;
import com.schoolmate.authentication.verification.dto.AccountEmailRequestDto;
import com.schoolmate.authentication.verification.dto.EmailVerificationRequestDto;
import com.schoolmate.authentication.verification.dto.PasswordResetRequestDto;
import com.schoolmate.authentication.verification.enums.VerificationPurpose;
import com.schoolmate.authentication.verification.service.VerificationCodeService;
import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.systemservices.security.jwt.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class LoginService {

    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SessionTokenService refreshTokenService;
    private final VerificationCodeService verificationCodeService;
    private final AuditService auditService;

    public LoginService(UserAccountRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                        SessionTokenService refreshTokenService, VerificationCodeService verificationCodeService,
                        AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.verificationCodeService = verificationCodeService;
        this.auditService = auditService;
    }

    public LoginResponseDto login(LoginRequestDto request) {
        UserAccountEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }
        if (!user.isActive()) {
            throw ApiException.unauthorized("Please verify your email before logging in");
        }

        auditService.log(user.getSchoolId(), user.getId(), "LOGIN", "User", user.getId(), user.getEmail());
        return issueTokens(user);
    }

    public LoginResponseDto refresh(String rawRefreshToken) {
        UUID userId = refreshTokenService.validateAndConsume(rawRefreshToken);
        UserAccountEntity user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Account no longer exists"));

        if (!user.isActive()) {
            throw ApiException.unauthorized("Account is disabled");
        }

        return issueTokens(user);
    }

    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    /** Verifies the OTP sent at sign-up, activates the account, and logs the user straight in. */
    public LoginResponseDto verifyEmail(EmailVerificationRequestDto request) {
        UserAccountEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> ApiException.badRequest("Invalid or expired code"));

        verificationCodeService.verify(user, VerificationPurpose.EMAIL_VERIFICATION, request.code());

        user.setActive(true);
        user = userRepository.save(user);

        auditService.log(user.getSchoolId(), user.getId(), "EMAIL_VERIFIED", "User", user.getId(), user.getEmail());
        return issueTokens(user);
    }

    /** Always succeeds from the caller's point of view, whether or not the email exists — avoids leaking who has an account. */
    public void resendVerification(AccountEmailRequestDto request) {
        userRepository.findByEmail(request.email())
                .filter(user -> !user.isActive())
                .ifPresent(verificationCodeService::issueEmailVerification);
    }

    public void forgotPassword(AccountEmailRequestDto request) {
        userRepository.findByEmail(request.email())
                .ifPresent(verificationCodeService::issuePasswordReset);
    }

    public void resetPassword(PasswordResetRequestDto request) {
        UserAccountEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> ApiException.badRequest("Invalid or expired code"));

        verificationCodeService.verify(user, VerificationPurpose.PASSWORD_RESET, request.code());

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenService.revokeAllSessions(user.getId());

        auditService.log(user.getSchoolId(), user.getId(), "PASSWORD_RESET", "User", user.getId(), user.getEmail());
    }

    private LoginResponseDto issueTokens(UserAccountEntity user) {
        String accessToken = jwtService.issue(user.getId(), user.getSchoolId(), user.getEmail(), user.getRole());
        String refreshToken = refreshTokenService.issue(user.getId());
        return LoginResponseDto.of(accessToken, refreshToken, user);
    }
}
