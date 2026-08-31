package com.schoolmate.notification.event;

public record SchoolWelcomeEvent(String adminEmail, String adminFullName, String schoolName, int trialDays) {
}
