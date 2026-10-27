package com.schoolmate.studentmanagement.records.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.util.UUID;

public record StudentRequest(
        @NotBlank String admissionNumber,
        @NotBlank String fullName,
        LocalDate dateOfBirth,
        String gender,
        UUID classArmId,
        String guardianName,
        String guardianPhone,
        @Email String guardianEmail
) {
}
