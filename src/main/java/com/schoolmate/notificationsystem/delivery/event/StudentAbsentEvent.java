package com.schoolmate.notificationsystem.delivery.event;

import java.time.LocalDate;

public record StudentAbsentEvent(String guardianPhone, String guardianEmail, String studentFullName, LocalDate date) {
}
