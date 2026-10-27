package com.schoolmate.notificationsystem.sms.service;

import com.schoolmate.systemservices.resilience.ResilienceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

/** Sends SMS through Termii, protected by exponential backoff retries and circuit breaker. */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    private final RestClient restClient;
    private final ResilienceService resilienceService;
    private final String apiKey;
    private final String senderId;

    public SmsService(@Value("${app.termii.base-url}") String baseUrl,
                       @Value("${app.termii.api-key}") String apiKey,
                       @Value("${app.termii.sender-id}") String senderId,
                       ResilienceService resilienceService) {
        this.resilienceService = resilienceService;
        this.apiKey = apiKey;
        this.senderId = senderId;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .build();
    }

    public void send(String phoneNumber, String message) {
        resilienceService.executeWithResilience(
                "termii-sms",
                3,
                1000,
                () -> {
                    restClient.post()
                            .uri("/api/sms/send")
                            .body(Map.of(
                                    "to", phoneNumber,
                                    "from", senderId,
                                    "sms", message,
                                    "type", "plain",
                                    "channel", "generic",
                                    "api_key", apiKey
                            ))
                            .retrieve()
                            .toBodilessEntity();
                    return true;
                },
                () -> {
                    log.error("Failed to send SMS to {} after exhausting retries.", phoneNumber);
                    return false;
                }
        );
    }
}
