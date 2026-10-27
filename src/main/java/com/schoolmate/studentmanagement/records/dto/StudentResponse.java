package com.schoolmate.studentmanagement.records.dto;

import com.schoolmate.studentmanagement.records.entity.Student;

import java.time.LocalDate;
import java.util.UUID;

public record StudentResponse(
        UUID id,
        String admissionNumber,
        String fullName,
        LocalDate dateOfBirth,
        String gender,
        UUID classArmId,
        String className,
        String guardianName,
        String guardianPhone,
        String guardianEmail,
        boolean active
) {
    public static StudentResponse from(Student student) {
        var arm = student.getClassArm();
        return new StudentResponse(
                student.getId(),
                student.getAdmissionNumber(),
                student.getFullName(),
                student.getDateOfBirth(),
                student.getGender(),
                arm != null ? arm.getId() : null,
                arm != null ? arm.getSchoolClass().getName() + " " + arm.getName() : null,
                student.getGuardianName(),
                student.getGuardianPhone(),
                student.getGuardianEmail(),
                student.isActive()
        );
    }
}
