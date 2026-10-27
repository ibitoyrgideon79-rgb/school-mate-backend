package com.schoolmate.paymentsystem.schoolfees.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record FeeStructureRequest(
        @NotNull UUID classId,
        @NotNull UUID termId,
        @NotBlank String name,
        @NotNull @DecimalMin("0.0") BigDecimal amount
) {
}
