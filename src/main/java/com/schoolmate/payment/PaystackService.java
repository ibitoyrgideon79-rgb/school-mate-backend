package com.schoolmate.payment;

import com.schoolmate.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/** Thin wrapper around the Paystack transaction API — used for one-off fee payments and recurring subscription billing. */
@Service
public class PaystackService {

    private final RestClient restClient;

    public PaystackService(@Value("${app.paystack.base-url}") String baseUrl,
                            @Value("${app.paystack.secret-key}") String secretKey) {
        this.restClient = RestClient.builder()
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

        Map<String, Object> response = restClient.post()
                .uri("/transaction/initialize")
                .body(body)
                .retrieve()
                .body(Map.class);

        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return new PaymentInitResponse((String) data.get("authorization_url"), (String) data.get("reference"));
    }

    @SuppressWarnings("unchecked")
    public boolean verify(String reference) {
        Map<String, Object> response = restClient.get()
                .uri("/transaction/verify/{reference}", reference)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            throw ApiException.badRequest("Could not reach Paystack");
        }
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return data != null && "success".equals(data.get("status"));
    }
}
