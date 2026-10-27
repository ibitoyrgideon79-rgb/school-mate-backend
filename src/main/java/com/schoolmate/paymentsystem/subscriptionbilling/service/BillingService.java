package com.schoolmate.paymentsystem.subscriptionbilling.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.schoolmate.paymentsystem.integrations.paystack.dto.PaymentInitResponse;
import com.schoolmate.paymentsystem.integrations.paystack.entity.ProcessedWebhookEvent;
import com.schoolmate.paymentsystem.integrations.paystack.repository.ProcessedWebhookEventRepository;
import com.schoolmate.paymentsystem.integrations.paystack.service.PaystackService;
import com.schoolmate.paymentsystem.subscriptionbilling.dto.BillingStatusResponse;
import com.schoolmate.schoolmanagement.onboarding.entity.School;
import com.schoolmate.schoolmanagement.onboarding.enums.SubscriptionStatus;
import com.schoolmate.schoolmanagement.onboarding.repository.SchoolRepository;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.systemservices.shared.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

/** Flat-fee subscription billing per school: a free trial, then a recurring Paystack charge. */
@Service
public class BillingService {

    private static final Logger log = LoggerFactory.getLogger(BillingService.class);
    private static final int RENEWAL_PERIOD_DAYS = 31;

    private final SchoolRepository schoolRepository;
    private final PaystackService paystackService;
    private final ProcessedWebhookEventRepository processedWebhookEventRepository;
    private final ObjectMapper objectMapper;
    private final String planCode;
    private final BigDecimal planAmount;
    private final String webhookSecret;

    public BillingService(SchoolRepository schoolRepository, PaystackService paystackService,
                           ProcessedWebhookEventRepository processedWebhookEventRepository,
                           ObjectMapper objectMapper,
                           @Value("${app.billing.plan-code}") String planCode,
                           @Value("${app.billing.plan-amount}") BigDecimal planAmount,
                           @Value("${app.paystack.secret-key}") String webhookSecret) {
        this.schoolRepository = schoolRepository;
        this.paystackService = paystackService;
        this.processedWebhookEventRepository = processedWebhookEventRepository;
        this.objectMapper = objectMapper;
        this.planCode = planCode;
        this.planAmount = planAmount;
        this.webhookSecret = webhookSecret;
    }

    public BillingStatusResponse status() {
        School school = currentSchool();
        return new BillingStatusResponse(
                school.getSubscriptionStatus(), school.getTrialEndsAt(), school.getCurrentPeriodEnd(),
                isBlocked(school), planAmount
        );
    }

    public PaymentInitResponse checkout(String callbackUrl) {
        School school = currentSchool();
        if (planCode == null || planCode.isBlank()) {
            throw ApiException.badRequest("Billing isn't configured yet — set PAYSTACK_PLAN_CODE.");
        }

        return paystackService.initialize(
                school.getEmail(), planAmount, callbackUrl, planCode,
                Map.of("schoolId", school.getId().toString())
        );
    }

    public boolean isBlocked(School school) {
        return switch (school.getSubscriptionStatus()) {
            case ACTIVE -> false;
            case TRIALING -> school.getTrialEndsAt() != null && Instant.now().isAfter(school.getTrialEndsAt());
            case PAST_DUE, CANCELED -> true;
        };
    }

    /** Called by Paystack, unauthenticated — verified via HMAC signature instead of a JWT. */
    @Transactional
    public void handleWebhook(String rawBody, String signature) {
        if (!signatureValid(rawBody, signature)) {
            throw ApiException.unauthorized("Invalid webhook signature");
        }

        JsonNode payload;
        try {
            payload = objectMapper.readTree(rawBody);
        } catch (Exception e) {
            throw ApiException.badRequest("Malformed webhook payload");
        }

        String event = payload.path("event").asText();
        JsonNode data = payload.path("data");

        // Extract a deterministic unique event ID
        String eventId = extractEventId(payload, data);

        // Idempotency: Reject replay / duplicated webhook events
        if (eventId != null && processedWebhookEventRepository.existsByEventId(eventId)) {
            log.info("Paystack webhook event already processed (idempotent skip): eventId={}, event={}", eventId, event);
            return;
        }

        switch (event) {
            case "charge.success" -> onChargeSuccess(data);
            case "subscription.disable", "subscription.not_renew" -> onSubscriptionEnded(data);
            default -> log.info("Ignoring unhandled Paystack webhook event: {}", event);
        }

        if (eventId != null) {
            processedWebhookEventRepository.save(new ProcessedWebhookEvent(eventId, event));
        }
    }

    private String extractEventId(JsonNode payload, JsonNode data) {
        if (data.hasNonNull("id")) {
            return payload.path("event").asText() + ":" + data.path("id").asText();
        }
        if (data.hasNonNull("reference")) {
            return payload.path("event").asText() + ":" + data.path("reference").asText();
        }
        return null;
    }

    private void onChargeSuccess(JsonNode data) {
        UUID schoolId = schoolIdFromMetadata(data);
        if (schoolId == null) {
            log.warn("charge.success webhook had no schoolId metadata, ignoring");
            return;
        }

        schoolRepository.findById(schoolId).ifPresent(school -> {
            school.setSubscriptionStatus(SubscriptionStatus.ACTIVE);
            school.setCurrentPeriodEnd(Instant.now().plus(RENEWAL_PERIOD_DAYS, ChronoUnit.DAYS));
            if (data.hasNonNull("customer") && data.path("customer").hasNonNull("customer_code")) {
                school.setPaystackCustomerCode(data.path("customer").path("customer_code").asText());
            }
            schoolRepository.save(school);
        });
    }

    private void onSubscriptionEnded(JsonNode data) {
        String customerCode = data.path("customer").path("customer_code").asText(null);
        if (customerCode == null) {
            return;
        }
        schoolRepository.findByPaystackCustomerCode(customerCode).ifPresent(school -> {
            school.setSubscriptionStatus(SubscriptionStatus.CANCELED);
            schoolRepository.save(school);
        });
    }

    private UUID schoolIdFromMetadata(JsonNode data) {
        String raw = data.path("metadata").path("schoolId").asText(null);
        try {
            return raw != null ? UUID.fromString(raw) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean signatureValid(String rawBody, String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] hash = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).equals(signature);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            return false;
        }
    }

    private School currentSchool() {
        return schoolRepository.findById(TenantContext.require())
                .orElseThrow(() -> ApiException.notFound("School not found"));
    }
}
