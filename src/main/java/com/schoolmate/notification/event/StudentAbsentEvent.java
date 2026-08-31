package com.schoolmate.notification.event;

import java.time.LocalDate;

public record StudentAbsentEvent(String guardianPhone, String studentFullName, LocalDate date) {
}
