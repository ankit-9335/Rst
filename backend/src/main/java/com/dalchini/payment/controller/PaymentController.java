package com.dalchini.payment.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.payment.dto.InitiatePaymentRequest;
import com.dalchini.payment.dto.PaymentResponse;
import com.dalchini.payment.dto.RefundResponse;
import com.dalchini.payment.dto.VerifyPaymentRequest;
import com.dalchini.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initiate")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> initiatePayment(@Valid @RequestBody InitiatePaymentRequest request) {
        return ApiResponse.success(paymentService.initiatePayment(request), "Payment initiated");
    }

    @PostMapping("/verify")
    public ApiResponse<PaymentResponse> verifyPayment(@Valid @RequestBody VerifyPaymentRequest request) {
        return ApiResponse.success(paymentService.verifyPayment(request), "Payment verified successfully");
    }

    @GetMapping("/order/{orderId}")
    public ApiResponse<PaymentResponse> getPaymentByOrderId(@PathVariable Long orderId) {
        return ApiResponse.success(paymentService.getPaymentByOrderId(orderId));
    }

    @PostMapping("/refund/{orderId}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<RefundResponse> refundPayment(
            @PathVariable Long orderId,
            @RequestParam(required = false) String reason) {
        return ApiResponse.success(paymentService.refundPayment(orderId, reason), "Refund processed successfully");
    }

    @PostMapping("/webhook")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<String> handleWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signatureHeader,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventIdHeader) {
        paymentService.processWebhook(payload, signatureHeader, eventIdHeader);
        return ApiResponse.success("Webhook received");
    }
}
