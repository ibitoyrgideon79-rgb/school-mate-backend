package com.schoolmate.notificationsystem.email.service;

import com.schoolmate.systemservices.resilience.ResilienceService;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/** Sends transactional email through ZeptoMail's SMTP relay, protected by retries and circuit breaker. */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final ResilienceService resilienceService;
    private final String fromAddress;
    private final String fromName;

    public EmailService(JavaMailSender mailSender,
                         ResilienceService resilienceService,
                         @Value("${app.mail.from-address}") String fromAddress,
                         @Value("${app.mail.from-name}") String fromName) {
        this.mailSender = mailSender;
        this.resilienceService = resilienceService;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
    }

    public void send(String toEmail, String toName, String subject, String htmlBody) {
        resilienceService.executeWithResilience(
                "zeptomail-email",
                3,
                1000,
                () -> {
                    try {
                        MimeMessage message = mailSender.createMimeMessage();
                        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
                        helper.setFrom(fromAddress, fromName);
                        helper.setTo(toEmail);
                        helper.setSubject(subject);
                        helper.setText(htmlBody, true);
                        mailSender.send(message);
                        return true;
                    } catch (Exception e) {
                        throw new RuntimeException("Email dispatch failed: " + e.getMessage(), e);
                    }
                },
                () -> {
                    log.error("Failed to send email to {} after exhausting retries.", toEmail);
                    return false;
                }
        );
    }
}
