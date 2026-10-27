package com.schoolmate.resultsmanagement.results.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record ScoreEntry(
        @NotNull UUID studentId,
        @DecimalMin("0") @DecimalMax("40") BigDecimal caScore,
        @DecimalMin("0") @DecimalMax("60") BigDecimal examScore
) {
}
