package com.schoolmate.authentication.verification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetRequestDto(
        @Email @NotBlank String email,
        @NotBlank String code,
        @NotBlank @Size(min = 8, message = "must be at least 8 characters") String newPassword
) {
}
