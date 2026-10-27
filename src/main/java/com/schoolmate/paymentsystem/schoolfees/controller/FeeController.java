package com.schoolmate.paymentsystem.schoolfees.controller;

import com.schoolmate.systemservices.shared.ApiResponse;
import com.schoolmate.paymentsystem.schoolfees.dto.*;
import com.schoolmate.paymentsystem.schoolfees.service.FeeService;
import com.schoolmate.paymentsystem.integrations.paystack.dto.PaymentInitResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/fees")
public class FeeController {

    private final FeeService feeService;

    public FeeController(FeeService feeService) {
        this.feeService = feeService;
    }

    @GetMapping("/structures")
    public ApiResponse<List<FeeStructureResponse>> listStructures() {
        return ApiResponse.ok(feeService.listFeeStructures());
    }

    @PostMapping("/structures")
    public ApiResponse<FeeStructureResponse> createStructure(@Valid @RequestBody FeeStructureRequest request) {
        return ApiResponse.ok(feeService.createFeeStructure(request));
    }

    @PostMapping("/invoices/generate")
    public ApiResponse<List<InvoiceResponse>> generateInvoices(@RequestParam UUID classArmId, @RequestParam UUID termId) {
        return ApiResponse.ok(feeService.generateInvoices(classArmId, termId));
    }

    @GetMapping("/invoices/student/{studentId}")
    public ApiResponse<List<InvoiceResponse>> listForStudent(@PathVariable UUID studentId) {
        return ApiResponse.ok(feeService.listInvoicesForStudent(studentId));
    }

    @PostMapping("/invoices/{invoiceId}/pay")
    public ApiResponse<PaymentInitResponse> pay(@PathVariable UUID invoiceId, @RequestParam String callbackUrl) {
        return ApiResponse.ok(feeService.initiatePayment(invoiceId, callbackUrl));
    }

    @GetMapping("/invoices/verify")
    public ApiResponse<InvoiceResponse> verify(@RequestParam String reference) {
        return ApiResponse.ok(feeService.confirmPayment(reference));
    }
}
