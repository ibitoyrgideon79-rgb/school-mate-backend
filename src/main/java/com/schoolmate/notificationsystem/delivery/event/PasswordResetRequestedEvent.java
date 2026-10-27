package com.schoolmate.notificationsystem.delivery.event;

public record PasswordResetRequestedEvent(String email, String fullName, String code) {
}
