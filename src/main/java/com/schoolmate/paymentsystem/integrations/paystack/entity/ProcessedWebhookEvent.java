package com.schoolmate.paymentsystem.integrations.paystack.entity;

import com.schoolmate.systemservices.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Tracks processed Paystack webhook events to guarantee strict idempotency
 * and prevent replay attacks or duplicate charge processing.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "processed_webhook_events", uniqueConstraints = @UniqueConstraint(columnNames = "event_id"))
public class ProcessedWebhookEvent extends BaseEntity {

    @Column(name = "event_id", nullable = false, unique = true)
    private String eventId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt = Instant.now();

    public ProcessedWebhookEvent(String eventId, String eventType) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.processedAt = Instant.now();
    }
}
