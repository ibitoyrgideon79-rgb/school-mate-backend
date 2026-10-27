package com.schoolmate.academicmanagement.setup.dto;

import jakarta.validation.constraints.NotBlank;

public record SessionRequest(@NotBlank String label, boolean current) {
}
