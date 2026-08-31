package com.schoolmate.billing.dto;

import com.schoolmate.school.enums.SubscriptionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record BillingStatusResponse(SubscriptionStatus status, Instant trialEndsAt, Instant currentPeriodEnd,
                                     boolean accessBlocked, BigDecimal planAmount) {
}
