package com.dalchini.payment.gateway;

import com.dalchini.common.util.MoneyUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@Profile("!prod")
public class MockRazorpayPaymentGateway implements PaymentGateway {

    private String lastOrderId;
    private Long lastAmountPaise;
    private String lastCurrency = "INR";

    @Override
    public Map<String, Object> createOrder(BigDecimal amount, String currency, String receipt) {
        log.info("[MOCK RAZORPAY] Creating order with amount: {}, currency: {}, receipt: {}", amount, currency, receipt);
        String mockRazorpayOrderId = "order_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        long amountPaise = MoneyUtil.toPaise(amount);
        String resolvedCurrency = currency != null ? currency : "INR";
        this.lastOrderId = mockRazorpayOrderId;
        this.lastAmountPaise = amountPaise;
        this.lastCurrency = resolvedCurrency;
        
        Map<String, Object> response = new HashMap<>();
        response.put("id", mockRazorpayOrderId);
        response.put("entity", "order");
        response.put("amount", amountPaise);
        response.put("currency", resolvedCurrency);
        response.put("receipt", receipt);
        response.put("status", "created");
        return response;
    }

    @Override
    public boolean verifySignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        log.info("[MOCK RAZORPAY] Verifying signature for order: {}, payment: {}", razorpayOrderId, razorpayPaymentId);
        // In mock mode, treat any non-empty signature (or "mock_signature" or real hmac) as valid
        return razorpaySignature != null && !razorpaySignature.trim().isEmpty();
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signatureHeader) {
        log.info("[MOCK RAZORPAY] Verifying webhook signature");
        return payload != null && signatureHeader != null && !signatureHeader.trim().isEmpty();
    }

    @Override
    public Map<String, Object> fetchPaymentDetails(String razorpayPaymentId) {
        log.info("[MOCK RAZORPAY] Fetching payment details for: {}", razorpayPaymentId);
        Map<String, Object> response = new HashMap<>();
        response.put("id", razorpayPaymentId);
        response.put("status", "captured");
        response.put("method", "upi");
        if (lastOrderId != null) {
            response.put("order_id", lastOrderId);
        }
        if (lastAmountPaise != null) {
            response.put("amount", lastAmountPaise);
        }
        response.put("currency", lastCurrency);
        return response;
    }

    @Override
    public Map<String, Object> initiateRefund(String razorpayPaymentId, BigDecimal amount, String reason) {
        log.info("[MOCK RAZORPAY] Initiating refund for payment: {}, amount: {}, reason: {}", razorpayPaymentId, amount, reason);
        String mockRefundId = "rfnd_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        
        Map<String, Object> response = new HashMap<>();
        response.put("id", mockRefundId);
        response.put("entity", "refund");
        response.put("amount", MoneyUtil.toPaise(amount));
        response.put("status", "processed");
        response.put("payment_id", razorpayPaymentId);
        return response;
    }
}
