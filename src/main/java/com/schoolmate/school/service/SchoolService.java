package com.schoolmate.school.service;

import com.schoolmate.auth.dto.AuthResponse;
import com.schoolmate.auth.entity.User;
import com.schoolmate.auth.repository.UserRepository;
import com.schoolmate.auth.service.RefreshTokenService;
import com.schoolmate.common.ApiException;
import com.schoolmate.common.Role;
import com.schoolmate.notification.event.SchoolWelcomeEvent;
import com.schoolmate.school.dto.SchoolRegisterRequest;
import com.schoolmate.school.dto.SchoolResponse;
import com.schoolmate.school.entity.School;
import com.schoolmate.school.repository.SchoolRepository;
import com.schoolmate.security.JwtService;
import com.schoolmate.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class SchoolService {

    private final SchoolRepository schoolRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final ApplicationEventPublisher eventPublisher;
    private final int trialDays;

    public SchoolService(SchoolRepository schoolRepository, UserRepository userRepository,
                          PasswordEncoder passwordEncoder, JwtService jwtService, RefreshTokenService refreshTokenService,
                          ApplicationEventPublisher eventPublisher, @Value("${app.billing.trial-days}") int trialDays) {
        this.schoolRepository = schoolRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.eventPublisher = eventPublisher;
        this.trialDays = trialDays;
    }

    @Transactional
    public AuthResponse register(SchoolRegisterRequest request) {
        if (schoolRepository.existsBySubdomain(request.subdomain())) {
            throw ApiException.conflict("Subdomain already taken");
        }
        if (userRepository.existsByEmail(request.adminEmail())) {
            throw ApiException.conflict("Email already in use");
        }

        School school = new School();
        school.setName(request.schoolName());
        school.setSubdomain(request.subdomain());
        school.setEmail(request.adminEmail());
        school.setTrialEndsAt(Instant.now().plus(trialDays, ChronoUnit.DAYS));
        school = schoolRepository.save(school);

        User admin = new User();
        admin.setSchoolId(school.getId());
        admin.setFullName(request.adminFullName());
        admin.setEmail(request.adminEmail());
        admin.setPhone(request.adminPhone());
        admin.setPasswordHash(passwordEncoder.encode(request.adminPassword()));
        admin.setRole(Role.SCHOOL_ADMIN);
        admin = userRepository.save(admin);

        eventPublisher.publishEvent(new SchoolWelcomeEvent(admin.getEmail(), admin.getFullName(), school.getName(), trialDays));

        String token = jwtService.issue(admin.getId(), school.getId(), admin.getEmail(), admin.getRole());
        String refreshToken = refreshTokenService.issue(admin.getId());
        return AuthResponse.of(token, refreshToken, admin);
    }

    public SchoolResponse getCurrent() {
        School school = schoolRepository.findById(TenantContext.get())
                .orElseThrow(() -> ApiException.notFound("School not found"));
        return SchoolResponse.from(school);
    }
}
