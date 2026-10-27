package com.schoolmate.notificationsystem.delivery.event;

public record SchoolWelcomeEvent(String adminEmail, String adminFullName, String schoolName, int trialDays) {
}
