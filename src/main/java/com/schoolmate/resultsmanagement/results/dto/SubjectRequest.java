package com.schoolmate.resultsmanagement.results.dto;

import jakarta.validation.constraints.NotBlank;

public record SubjectRequest(@NotBlank String name, String code) {
}
