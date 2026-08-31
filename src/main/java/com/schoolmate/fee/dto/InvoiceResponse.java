package com.schoolmate.fee.dto;

import com.schoolmate.fee.entity.Invoice;
import com.schoolmate.fee.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record InvoiceResponse(UUID id, UUID studentId, String studentName, String description,
                                BigDecimal amountDue, BigDecimal amountPaid, InvoiceStatus status) {

    public static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getStudent().getId(),
                invoice.getStudent().getFullName(),
                invoice.getDescription(),
                invoice.getAmountDue(),
                invoice.getAmountPaid(),
                invoice.getStatus()
        );
    }
}
