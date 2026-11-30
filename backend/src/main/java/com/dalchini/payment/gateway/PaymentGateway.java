package com.dalchini.payment.gateway;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Abstraction over the payment gateway (Razorpay).
 * Allows swapping between a real implementation and a mock for development.
 */
public interface PaymentGateway {

    /**
     * Create an order on the payment gateway.
     * @return A map containing at least: "id" (gateway order id), "amount", "currency", "status"
     */
    Map<String, Object> createOrder(BigDecimal amount, String currency, String receipt);

    /**
     * Verify the payment signature to ensure it was not tampered with.
     * @return true if valid
     */
    boolean verifySignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature);

    /**
     * Verify the webhook payload signature header.
     * @return true if authentic
     */
    boolean verifyWebhookSignature(String payload, String signatureHeader);

    /**
     * Fetch payment details from the gateway.
     * @return A map containing payment details: "id", "method", "status", etc.
     */
    Map<String, Object> fetchPaymentDetails(String razorpayPaymentId);

    /**
     * Initiate a refund on the gateway.
     * @return A map containing: "id" (refund id), "amount", "status"
     */
    Map<String, Object> initiateRefund(String razorpayPaymentId, BigDecimal amount, String reason);
}
