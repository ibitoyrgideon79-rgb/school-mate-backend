package com.schoolmate.school.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SchoolRegisterRequest(
        @NotBlank String schoolName,
        @NotBlank @Pattern(regexp = "^[a-z0-9-]{3,40}$", message = "must be lowercase letters, numbers and dashes only") String subdomain,
        @NotBlank String adminFullName,
        @Email @NotBlank String adminEmail,
        @NotBlank String adminPhone,
        @Size(min = 8, message = "must be at least 8 characters") String adminPassword
) {
}
