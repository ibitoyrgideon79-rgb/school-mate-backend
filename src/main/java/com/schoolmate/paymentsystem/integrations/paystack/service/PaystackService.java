package com.schoolmate.paymentsystem.integrations.paystack.service;

import com.schoolmate.systemservices.resilience.ResilienceService;
import com.schoolmate.systemservices.shared.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/** Thin wrapper around the Paystack transaction API — protected by circuit breaker, timeouts, and retries. */
@Service
public class PaystackService {

    private final RestClient restClient;
    private final ResilienceService resilienceService;

    public PaystackService(@Value("${app.paystack.base-url}") String baseUrl,
                            @Value("${app.paystack.secret-key}") String secretKey,
                            ResilienceService resilienceService) {
        this.resilienceService = resilienceService;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + secretKey)
                .build();
    }

    public PaymentInitResponse initialize(String email, BigDecimal amountNaira, String callbackUrl) {
        return initialize(email, amountNaira, callbackUrl, null, null);
    }

    @SuppressWarnings("unchecked")
    public PaymentInitResponse initialize(String email, BigDecimal amountNaira, String callbackUrl,
                                           String planCode, Map<String, Object> metadata) {
        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("amount", amountNaira.multiply(BigDecimal.valueOf(100)).intValue());
        body.put("callback_url", callbackUrl);
        if (planCode != null && !planCode.isBlank()) {
            body.put("plan", planCode);
        }
        if (metadata != null) {
            body.put("metadata", metadata);
        }

        return resilienceService.executeWithResilience(
                "paystack-initialize",
                2,
                500,
                () -> {
                    Map<String, Object> response = restClient.post()
                            .uri("/transaction/initialize")
                            .body(body)
                            .retrieve()
                            .body(Map.class);

                    if (response == null || !response.containsKey("data")) {
                        throw ApiException.badRequest("Empty response from payment gateway");
                    }
                    Map<String, Object> data = (Map<String, Object>) response.get("data");
                    return new PaymentInitResponse((String) data.get("authorization_url"), (String) data.get("reference"));
                },
                () -> {
                    throw ApiException.badRequest("Payment gateway is temporarily unavailable. Please try again shortly.");
                }
        );
    }

    @SuppressWarnings("unchecked")
    public boolean verify(String reference) {
        return resilienceService.executeWithResilience(
                "paystack-verify",
                3,
                500,
                () -> {
                    Map<String, Object> response = restClient.get()
                            .uri("/transaction/verify/{reference}", reference)
                            .retrieve()
                            .body(Map.class);

                    if (response == null) {
                        throw ApiException.badRequest("Could not reach Paystack");
                    }
                    Map<String, Object> data = (Map<String, Object>) response.get("data");
                    return data != null && "success".equals(data.get("status"));
                },
                () -> false
        );
    }
}
