package com.schoolmate.paymentsystem.subscriptionbilling.controller;

import com.schoolmate.paymentsystem.subscriptionbilling.dto.BillingStatusResponse;
import com.schoolmate.paymentsystem.subscriptionbilling.service.BillingService;
import com.schoolmate.systemservices.shared.ApiResponse;
import com.schoolmate.paymentsystem.integrations.paystack.dto.PaymentInitResponse;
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
