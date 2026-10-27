package com.schoolmate.academicmanagement.setup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TermRequest(@NotNull UUID sessionId, @NotBlank String label, boolean current) {
}
