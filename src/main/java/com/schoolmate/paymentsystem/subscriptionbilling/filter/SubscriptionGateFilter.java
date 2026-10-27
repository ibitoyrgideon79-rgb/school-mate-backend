package com.schoolmate.paymentsystem.subscriptionbilling.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.schoolmate.paymentsystem.subscriptionbilling.service.BillingService;
import com.schoolmate.systemservices.shared.ApiResponse;
import com.schoolmate.schoolmanagement.onboarding.entity.School;
import com.schoolmate.schoolmanagement.onboarding.repository.SchoolRepository;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Blocks API access once a school's free trial has lapsed and no active subscription exists.
 * Runs after {@link com.schoolmate.systemservices.security.jwt.JwtAuthFilter}, so it only ever acts on requests
 * that already resolved a tenant; unauthenticated requests pass through untouched and are
 * handled by Spring Security's normal authorization as usual.
 */
@Component
public class SubscriptionGateFilter extends OncePerRequestFilter {

    private final SchoolRepository schoolRepository;
    private final BillingService billingService;
    private final ObjectMapper objectMapper;

    public SubscriptionGateFilter(SchoolRepository schoolRepository, BillingService billingService, ObjectMapper objectMapper) {
        this.schoolRepository = schoolRepository;
        this.billingService = billingService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();

        if (isExempt(path) || TenantContext.get() == null) {
            chain.doFilter(request, response);
            return;
        }

        School school = schoolRepository.findById(TenantContext.get()).orElse(null);
        if (school == null || !billingService.isBlocked(school)) {
            chain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_PAYMENT_REQUIRED);
        response.setContentType("application/json");
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.error("Your free trial has ended. Subscribe to keep using Schoolmate.")));
    }

    private boolean isExempt(String path) {
        return path.startsWith("/api/auth/") || path.equals("/api/schools/register")
                || path.startsWith("/api/billing/") || path.startsWith("/docs") || path.startsWith("/v3/api-docs");
    }
}
