package com.schoolmate.payment;

public record PaymentInitResponse(String authorizationUrl, String reference) {
}
