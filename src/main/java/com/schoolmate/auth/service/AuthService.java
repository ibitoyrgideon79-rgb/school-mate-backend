package com.schoolmate.auth.service;

import com.schoolmate.auth.dto.AuthResponse;
import com.schoolmate.auth.dto.LoginRequest;
import com.schoolmate.auth.entity.User;
import com.schoolmate.auth.repository.UserRepository;
import com.schoolmate.audit.service.AuditService;
import com.schoolmate.common.ApiException;
import com.schoolmate.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                        RefreshTokenService refreshTokenService, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.auditService = auditService;
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }

        auditService.log(user.getSchoolId(), user.getId(), "LOGIN", "User", user.getId(), user.getEmail());
        return issueTokens(user);
    }

    public AuthResponse refresh(String rawRefreshToken) {
        UUID userId = refreshTokenService.validateAndConsume(rawRefreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Account no longer exists"));

        if (!user.isActive()) {
            throw ApiException.unauthorized("Account is disabled");
        }

        return issueTokens(user);
    }

    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.issue(user.getId(), user.getSchoolId(), user.getEmail(), user.getRole());
        String refreshToken = refreshTokenService.issue(user.getId());
        return AuthResponse.of(accessToken, refreshToken, user);
    }
}
