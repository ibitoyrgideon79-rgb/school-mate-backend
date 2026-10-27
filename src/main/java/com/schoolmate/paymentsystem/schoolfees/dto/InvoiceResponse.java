package com.schoolmate.paymentsystem.schoolfees.dto;

import com.schoolmate.paymentsystem.schoolfees.entity.Invoice;
import com.schoolmate.paymentsystem.schoolfees.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InvoiceResponse(UUID id, UUID studentId, String studentName, String description,
                                BigDecimal amountDue, BigDecimal amountPaid, InvoiceStatus status,
                                String receiptNumber, Instant paidAt) {

    public static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getStudent().getId(),
                invoice.getStudent().getFullName(),
                invoice.getDescription(),
                invoice.getAmountDue(),
                invoice.getAmountPaid(),
                invoice.getStatus(),
                invoice.getReceiptNumber(),
                invoice.getPaidAt()
        );
    }
}
