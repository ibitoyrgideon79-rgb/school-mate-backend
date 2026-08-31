package com.schoolmate.billing.controller;

import com.schoolmate.billing.dto.BillingStatusResponse;
import com.schoolmate.billing.service.BillingService;
import com.schoolmate.common.ApiResponse;
import com.schoolmate.payment.PaymentInitResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/billing")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping("/status")
    public ApiResponse<BillingStatusResponse> status() {
        return ApiResponse.ok(billingService.status());
    }

    @PostMapping("/checkout")
    public ApiResponse<PaymentInitResponse> checkout(@RequestParam String callbackUrl) {
        return ApiResponse.ok(billingService.checkout(callbackUrl));
    }

    /** Called by Paystack's servers directly — no JWT, verified by HMAC signature instead. */
    @PostMapping("/webhook")
    public void webhook(@RequestBody String rawBody, @RequestHeader("x-paystack-signature") String signature) {
        billingService.handleWebhook(rawBody, signature);
    }
}
