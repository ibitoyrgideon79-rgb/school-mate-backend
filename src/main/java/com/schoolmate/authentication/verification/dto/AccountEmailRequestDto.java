package com.schoolmate.authentication.verification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Used for both "resend verification" and "forgot password" — both just need an email. */
public record AccountEmailRequestDto(@Email @NotBlank String email) {
}
