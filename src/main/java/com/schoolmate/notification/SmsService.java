package com.schoolmate.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Sends SMS through Termii, used for attendance/fee alerts to parents. */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String senderId;

    public SmsService(@Value("${app.termii.base-url}") String baseUrl,
                       @Value("${app.termii.api-key}") String apiKey,
                       @Value("${app.termii.sender-id}") String senderId) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey;
        this.senderId = senderId;
    }

    public void send(String phoneNumber, String message) {
        try {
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
        } catch (Exception e) {
            log.warn("Failed to send SMS to {}: {}", phoneNumber, e.getMessage());
        }
    }
}
