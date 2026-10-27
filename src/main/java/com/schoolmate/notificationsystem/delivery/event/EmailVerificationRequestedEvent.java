package com.schoolmate.notificationsystem.delivery.event;

public record EmailVerificationRequestedEvent(String email, String fullName, String code) {
}
