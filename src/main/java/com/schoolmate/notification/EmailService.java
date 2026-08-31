package com.schoolmate.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** Sends transactional email through ZeptoMail (welcome emails, receipts, term reports). */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final RestClient restClient;
    private final String fromAddress;
    private final String fromName;

    public EmailService(@Value("${app.zeptomail.base-url}") String baseUrl,
                         @Value("${app.zeptomail.token}") String token,
                         @Value("${app.zeptomail.from-address}") String fromAddress,
                         @Value("${app.zeptomail.from-name}") String fromName) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", token)
                .build();
        this.fromAddress = fromAddress;
        this.fromName = fromName;
    }

    public void send(String toEmail, String toName, String subject, String htmlBody) {
        try {
            restClient.post()
                    .uri("")
                    .body(Map.of(
                            "from", Map.of("address", fromAddress, "name", fromName),
                            "to", List.of(Map.of("email_address", Map.of("address", toEmail, "name", toName))),
                            "subject", subject,
                            "htmlbody", htmlBody
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Failed to send email to {}: {}", toEmail, e.getMessage());
        }
    }
}
