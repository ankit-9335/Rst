package com.dalchini.payment.service;

import com.dalchini.payment.dto.InitiatePaymentRequest;
import com.dalchini.payment.dto.PaymentResponse;
import com.dalchini.payment.dto.RefundResponse;
import com.dalchini.payment.dto.VerifyPaymentRequest;

public interface PaymentService {
    PaymentResponse initiatePayment(InitiatePaymentRequest request);
    PaymentResponse verifyPayment(VerifyPaymentRequest request);
    PaymentResponse getPaymentByOrderId(Long orderId);
    RefundResponse refundPayment(Long orderId, String reason);
    void processWebhook(String payload, String signatureHeader);
    default void processWebhook(String payload, String signatureHeader, String eventIdHeader) {
        processWebhook(payload, signatureHeader);
    }
}
