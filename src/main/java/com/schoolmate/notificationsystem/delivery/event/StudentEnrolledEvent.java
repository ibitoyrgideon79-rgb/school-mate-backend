package com.schoolmate.notificationsystem.delivery.event;

/** Published when a student is enrolled — carries plain values only, not the entity, since it's handled after the transaction commits. */
public record StudentEnrolledEvent(String guardianPhone, String guardianEmail, String guardianName,
                                   String studentFullName) {
}
