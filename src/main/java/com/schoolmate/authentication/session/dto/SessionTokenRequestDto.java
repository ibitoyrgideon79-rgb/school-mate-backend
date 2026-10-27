package com.schoolmate.authentication.session.dto;

import jakarta.validation.constraints.NotBlank;

public record SessionTokenRequestDto(@NotBlank String refreshToken) {
}
