package com.schoolmate.academic.dto;

import jakarta.validation.constraints.NotBlank;

public record ClassRequest(@NotBlank String name, int level) {
}
