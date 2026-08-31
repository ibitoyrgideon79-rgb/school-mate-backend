package com.schoolmate.grading.dto;

import jakarta.validation.constraints.NotBlank;

public record SubjectRequest(@NotBlank String name, String code) {
}
