package com.schoolmate.paymentsystem.subscriptionbilling.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.schoolmate.paymentsystem.integrations.paystack.entity.ProcessedWebhookEvent;
import com.schoolmate.paymentsystem.integrations.paystack.repository.ProcessedWebhookEventRepository;
import com.schoolmate.paymentsystem.integrations.paystack.service.PaystackService;
import com.schoolmate.schoolmanagement.onboarding.entity.School;
import com.schoolmate.schoolmanagement.onboarding.enums.SubscriptionStatus;
import com.schoolmate.schoolmanagement.onboarding.repository.SchoolRepository;
import com.schoolmate.systemservices.shared.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock
    private SchoolRepository schoolRepository;
    @Mock
    private PaystackService paystackService;
    @Mock
    private ProcessedWebhookEventRepository processedWebhookEventRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private BillingService billingService;
    private final String secretKey = "test-secret-key";

    @BeforeEach
    void setUp() {
        billingService = new BillingService(
                schoolRepository,
                paystackService,
                processedWebhookEventRepository,
                objectMapper,
                "PLN_test123",
                BigDecimal.valueOf(25000),
                secretKey
        );
    }

    private String calculateSignature(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void handleWebhook_rejectsInvalidSignature() {
        String body = "{\"event\":\"charge.success\"}";
        assertThatThrownBy(() -> billingService.handleWebhook(body, "invalid-signature"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid webhook signature");
    }

    @Test
    void handleWebhook_processesChargeSuccess_andRecordsProcessedEvent() throws Exception {
        UUID schoolId = UUID.randomUUID();
        School school = new School();
        school.setId(schoolId);
        school.setSubscriptionStatus(SubscriptionStatus.TRIALING);

        String rawBody = String.format("""
                {
                  "event": "charge.success",
                  "data": {
                    "id": 123456,
                    "reference": "REF_TEST_999",
                    "metadata": {
                      "schoolId": "%s"
                    },
                    "customer": {
                      "customer_code": "CUS_001"
                    }
                  }
                }
                """, schoolId);

        String signature = calculateSignature(rawBody);

        when(processedWebhookEventRepository.existsByEventId("charge.success:123456")).thenReturn(false);
        when(schoolRepository.findById(schoolId)).thenReturn(Optional.of(school));

        billingService.handleWebhook(rawBody, signature);

        assertThat(school.getSubscriptionStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(school.getPaystackCustomerCode()).isEqualTo("CUS_001");
        assertThat(school.getCurrentPeriodEnd()).isNotNull();

        verify(schoolRepository).save(school);

        ArgumentCaptor<ProcessedWebhookEvent> eventCaptor = ArgumentCaptor.forClass(ProcessedWebhookEvent.class);
        verify(processedWebhookEventRepository).save(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getEventId()).isEqualTo("charge.success:123456");
        assertThat(eventCaptor.getValue().getEventType()).isEqualTo("charge.success");
    }

    @Test
    void handleWebhook_isIdempotent_ignoresDuplicateEvent() throws Exception {
        String rawBody = """
                {
                  "event": "charge.success",
                  "data": {
                    "id": 123456,
                    "reference": "REF_TEST_999"
                  }
                }
                """;
        String signature = calculateSignature(rawBody);

        when(processedWebhookEventRepository.existsByEventId("charge.success:123456")).thenReturn(true);

        billingService.handleWebhook(rawBody, signature);

        verify(schoolRepository, never()).findById(any());
        verify(schoolRepository, never()).save(any());
        verify(processedWebhookEventRepository, never()).save(any());
    }
}
