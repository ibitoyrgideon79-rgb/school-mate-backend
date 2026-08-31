package com.schoolmate.auth.service;

import com.schoolmate.audit.service.AuditService;
import com.schoolmate.auth.dto.AuthResponse;
import com.schoolmate.auth.dto.LoginRequest;
import com.schoolmate.auth.entity.User;
import com.schoolmate.auth.repository.UserRepository;
import com.schoolmate.common.ApiException;
import com.schoolmate.common.Role;
import com.schoolmate.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private AuditService auditService;

    private AuthService authService;
    private User activeUser;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService, refreshTokenService, auditService);

        activeUser = new User();
        activeUser.setId(UUID.randomUUID());
        activeUser.setSchoolId(UUID.randomUUID());
        activeUser.setEmail("admin@greenwood.sch.ng");
        activeUser.setFullName("Ada Okafor");
        activeUser.setPasswordHash("hashed-password");
        activeUser.setRole(Role.SCHOOL_ADMIN);
        activeUser.setActive(true);
    }

    @Test
    void login_succeedsWithCorrectCredentials() {
        when(userRepository.findByEmail(activeUser.getEmail())).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("correct-password", activeUser.getPasswordHash())).thenReturn(true);
        when(jwtService.issue(any(), any(), any(), any())).thenReturn("access-token");
        when(refreshTokenService.issue(activeUser.getId())).thenReturn("refresh-token");

        AuthResponse response = authService.login(new LoginRequest(activeUser.getEmail(), "correct-password"));

        assertThat(response.token()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.email()).isEqualTo(activeUser.getEmail());
    }

    @Test
    void login_rejectsWrongPassword() {
        when(userRepository.findByEmail(activeUser.getEmail())).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("wrong-password", activeUser.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest(activeUser.getEmail(), "wrong-password")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    void login_rejectsUnknownEmail() {
        when(userRepository.findByEmail("nobody@school.ng")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@school.ng", "whatever")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    void login_rejectsDeactivatedAccount() {
        activeUser.setActive(false);
        when(userRepository.findByEmail(activeUser.getEmail())).thenReturn(Optional.of(activeUser));

        assertThatThrownBy(() -> authService.login(new LoginRequest(activeUser.getEmail(), "correct-password")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid email or password");
    }
}
