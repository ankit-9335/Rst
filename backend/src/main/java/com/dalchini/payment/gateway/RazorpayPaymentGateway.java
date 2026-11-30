package com.dalchini.payment.gateway;

import com.dalchini.common.exception.PaymentException;
import com.dalchini.common.util.MoneyUtil;
import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;
import com.razorpay.Utils;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Production Razorpay payment gateway implementation using official Razorpay Java SDK
 * and HMAC-SHA256 signature verification.
 */
@Slf4j
@Component
@Profile("prod")
public class RazorpayPaymentGateway implements PaymentGateway {

    @Value("${app.razorpay.key-id}")
    private String keyId;

    @Value("${app.razorpay.key-secret}")
    private String keySecret;

    @Value("${app.razorpay.webhook-secret}")
    private String webhookSecret;

    private RazorpayClient razorpayClient;

    @PostConstruct
    public void init() throws RazorpayException {
        if (!StringUtils.hasText(keyId) || !StringUtils.hasText(keySecret) || !StringUtils.hasText(webhookSecret)) {
            throw new IllegalStateException("Razorpay credentials (key-id, key-secret, webhook-secret) must be configured in production");
        }
        this.razorpayClient = new RazorpayClient(keyId, keySecret);
    }

    @Override
    public Map<String, Object> createOrder(BigDecimal amount, String currency, String receipt) {
        try {
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", MoneyUtil.toPaise(amount));
            orderRequest.put("currency", currency != null ? currency : "INR");
            orderRequest.put("receipt", receipt);

            Order order = razorpayClient.orders.create(orderRequest);
            Map<String, Object> result = new HashMap<>();
            result.put("id", order.get("id"));
            result.put("amount", ((Number) order.get("amount")).longValue());
            result.put("currency", order.get("currency"));
            result.put("receipt", order.get("receipt"));
            result.put("status", order.get("status"));
            return result;
        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed for receipt {}: {}", receipt, e.getMessage());
            throw new PaymentException("Failed to create payment order with gateway");
        }
    }

    @Override
    public boolean verifySignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        if (!StringUtils.hasText(razorpayOrderId) || !StringUtils.hasText(razorpayPaymentId) || !StringUtils.hasText(razorpaySignature)) {
            return false;
        }
        try {
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_order_id", razorpayOrderId);
            attributes.put("razorpay_payment_id", razorpayPaymentId);
            attributes.put("razorpay_signature", razorpaySignature);
            return Utils.verifyPaymentSignature(attributes, keySecret);
        } catch (RazorpayException e) {
            log.warn("Razorpay payment signature verification error: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signatureHeader) {
        if (!StringUtils.hasText(payload) || !StringUtils.hasText(signatureHeader)) {
            return false;
        }
        try {
            return Utils.verifyWebhookSignature(payload, signatureHeader, webhookSecret);
        } catch (RazorpayException e) {
            log.warn("Razorpay webhook signature verification error: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public Map<String, Object> fetchPaymentDetails(String razorpayPaymentId) {
        try {
            Payment payment = razorpayClient.payments.fetch(razorpayPaymentId);
            Map<String, Object> result = new HashMap<>();
            result.put("id", payment.get("id"));
            result.put("order_id", payment.get("order_id"));
            result.put("status", payment.get("status"));
            result.put("method", payment.get("method"));
            result.put("currency", payment.get("currency"));
            Object amountObj = payment.get("amount");
            if (amountObj instanceof Number num) {
                result.put("amount", num.longValue());
            }
            return result;
        } catch (RazorpayException e) {
            log.error("Failed to fetch Razorpay payment {}: {}", razorpayPaymentId, e.getMessage());
            throw new PaymentException("Failed to verify payment details with gateway");
        }
    }

    @Override
    public Map<String, Object> initiateRefund(String razorpayPaymentId, BigDecimal amount, String reason) {
        try {
            JSONObject refundRequest = new JSONObject();
            refundRequest.put("amount", MoneyUtil.toPaise(amount));
            if (StringUtils.hasText(reason)) {
                JSONObject notes = new JSONObject();
                notes.put("reason", reason);
                refundRequest.put("notes", notes);
            }

            Refund refund = razorpayClient.payments.refund(razorpayPaymentId, refundRequest);
            Map<String, Object> result = new HashMap<>();
            result.put("id", refund.get("id"));
            result.put("amount", ((Number) refund.get("amount")).longValue());
            result.put("status", refund.get("status"));
            result.put("payment_id", refund.get("payment_id"));
            return result;
        } catch (RazorpayException e) {
            log.error("Razorpay refund failed for payment {}: {}", razorpayPaymentId, e.getMessage());
            throw new PaymentException("Failed to process refund with payment gateway");
        }
    }
}
