package com.schoolmate.academic.dto;

import jakarta.validation.constraints.NotBlank;

public record SessionRequest(@NotBlank String label, boolean current) {
}
