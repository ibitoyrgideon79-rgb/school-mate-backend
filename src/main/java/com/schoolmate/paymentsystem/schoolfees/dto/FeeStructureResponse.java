package com.schoolmate.paymentsystem.schoolfees.dto;

import com.schoolmate.paymentsystem.schoolfees.entity.FeeStructure;

import java.math.BigDecimal;
import java.util.UUID;

public record FeeStructureResponse(UUID id, UUID classId, String className, UUID termId, String name, BigDecimal amount) {

    public static FeeStructureResponse from(FeeStructure fee) {
        return new FeeStructureResponse(
                fee.getId(),
                fee.getSchoolClass().getId(),
                fee.getSchoolClass().getName(),
                fee.getTerm().getId(),
                fee.getName(),
                fee.getAmount()
        );
    }
}
