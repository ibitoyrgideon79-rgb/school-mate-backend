package com.schoolmate.paymentsystem.subscriptionbilling.dto;

import com.schoolmate.schoolmanagement.onboarding.enums.SubscriptionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record BillingStatusResponse(SubscriptionStatus status, Instant trialEndsAt, Instant currentPeriodEnd,
                                     boolean accessBlocked, BigDecimal planAmount) {
}
