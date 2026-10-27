package com.schoolmate.authentication.verification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EmailVerificationRequestDto(@Email @NotBlank String email, @NotBlank String code) {
}
