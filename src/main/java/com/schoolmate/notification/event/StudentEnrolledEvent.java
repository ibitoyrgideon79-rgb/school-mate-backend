package com.schoolmate.notification.event;

/** Published when a student is enrolled — carries plain values only, not the entity, since it's handled after the transaction commits. */
public record StudentEnrolledEvent(String guardianPhone, String guardianName, String studentFullName) {
}
