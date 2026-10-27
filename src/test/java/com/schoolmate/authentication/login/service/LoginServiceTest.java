package com.schoolmate.authentication.login.service;

import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.authentication.login.dto.LoginRequestDto;
import com.schoolmate.authentication.login.dto.LoginResponseDto;
import com.schoolmate.authentication.user.entity.UserAccountEntity;
import com.schoolmate.authentication.user.repository.UserAccountRepository;
import com.schoolmate.authentication.session.service.SessionTokenService;
import com.schoolmate.authentication.verification.service.VerificationCodeService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.systemservices.shared.Role;
import com.schoolmate.systemservices.security.jwt.JwtService;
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
class LoginServiceTest {

    @Mock
    private UserAccountRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private SessionTokenService refreshTokenService;
    @Mock
    private VerificationCodeService verificationCodeService;
    @Mock
    private AuditService auditService;

    private LoginService loginService;
    private UserAccountEntity activeUser;

    @BeforeEach
    void setUp() {
        loginService = new LoginService(userRepository, passwordEncoder, jwtService, refreshTokenService,
                verificationCodeService, auditService);

        activeUser = new UserAccountEntity();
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

        LoginResponseDto response = loginService.login(new LoginRequestDto(activeUser.getEmail(), "correct-password"));

        assertThat(response.token()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.email()).isEqualTo(activeUser.getEmail());
    }

    @Test
    void login_rejectsWrongPassword() {
        when(userRepository.findByEmail(activeUser.getEmail())).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("wrong-password", activeUser.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> loginService.login(new LoginRequestDto(activeUser.getEmail(), "wrong-password")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    void login_rejectsUnknownEmail() {
        when(userRepository.findByEmail("nobody@school.ng")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loginService.login(new LoginRequestDto("nobody@school.ng", "whatever")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    void login_rejectsUnverifiedAccountEvenWithCorrectPassword() {
        activeUser.setActive(false);
        when(userRepository.findByEmail(activeUser.getEmail())).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("correct-password", activeUser.getPasswordHash())).thenReturn(true);

        assertThatThrownBy(() -> loginService.login(new LoginRequestDto(activeUser.getEmail(), "correct-password")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("verify your email");
    }
}
