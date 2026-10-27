package com.schoolmate.schoolmanagement.onboarding.service;

import com.schoolmate.authentication.user.entity.UserAccountEntity;
import com.schoolmate.authentication.user.repository.UserAccountRepository;
import com.schoolmate.authentication.verification.service.VerificationCodeService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.systemservices.shared.Role;
import com.schoolmate.notificationsystem.delivery.event.SchoolWelcomeEvent;
import com.schoolmate.schoolmanagement.onboarding.dto.SchoolRegisterRequest;
import com.schoolmate.schoolmanagement.onboarding.dto.SchoolRegisterResponse;
import com.schoolmate.schoolmanagement.onboarding.dto.SchoolResponse;
import com.schoolmate.schoolmanagement.onboarding.entity.School;
import com.schoolmate.schoolmanagement.onboarding.repository.SchoolRepository;
import com.schoolmate.systemservices.security.tenant.TenantContext;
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
    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final VerificationCodeService verificationCodeService;
    private final ApplicationEventPublisher eventPublisher;
    private final int trialDays;

    public SchoolService(SchoolRepository schoolRepository, UserAccountRepository userRepository,
                          PasswordEncoder passwordEncoder, VerificationCodeService verificationCodeService,
                          ApplicationEventPublisher eventPublisher, @Value("${app.billing.trial-days}") int trialDays) {
        this.schoolRepository = schoolRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.verificationCodeService = verificationCodeService;
        this.eventPublisher = eventPublisher;
        this.trialDays = trialDays;
    }

    /** Creates the school + admin account (inactive until the admin verifies their email) — no login yet. */
    @Transactional
    public SchoolRegisterResponse register(SchoolRegisterRequest request) {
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

        UserAccountEntity admin = new UserAccountEntity();
        admin.setSchoolId(school.getId());
        admin.setFullName(request.adminFullName());
        admin.setEmail(request.adminEmail());
        admin.setPhone(request.adminPhone() == null || request.adminPhone().isBlank() ? null : request.adminPhone());
        admin.setPasswordHash(passwordEncoder.encode(request.adminPassword()));
        admin.setRole(Role.SCHOOL_ADMIN);
        admin.setActive(false);
        admin = userRepository.save(admin);

        eventPublisher.publishEvent(new SchoolWelcomeEvent(admin.getEmail(), admin.getFullName(), school.getName(), trialDays));
        verificationCodeService.issueEmailVerification(admin);

        return new SchoolRegisterResponse("Check your email for a verification code to activate your account.", admin.getEmail());
    }

    public SchoolResponse getCurrent() {
        School school = schoolRepository.findById(TenantContext.require())
                .orElseThrow(() -> ApiException.notFound("School not found"));
        return SchoolResponse.from(school);
    }
}
