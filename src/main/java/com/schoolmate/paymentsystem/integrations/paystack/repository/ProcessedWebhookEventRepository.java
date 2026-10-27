package com.schoolmate.paymentsystem.integrations.paystack.repository;

import com.schoolmate.paymentsystem.integrations.paystack.entity.ProcessedWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessedWebhookEventRepository extends JpaRepository<ProcessedWebhookEvent, UUID> {
    boolean existsByEventId(String eventId);
}
