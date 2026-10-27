package com.schoolmate.paymentsystem.integrations.paystack.dto;

public record PaymentInitResponse(String authorizationUrl, String reference) {
}
