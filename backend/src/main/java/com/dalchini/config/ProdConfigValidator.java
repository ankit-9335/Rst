package com.dalchini.config;

import com.dalchini.payment.gateway.MockRazorpayPaymentGateway;
import com.dalchini.payment.gateway.PaymentGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Fails fast on production startup if critical security or payment secrets
 * are missing, placeholder values, or if a mock payment gateway is active.
 */
@Component
@Profile("prod")
@RequiredArgsConstructor
public class ProdConfigValidator implements ApplicationRunner {

    private final PaymentGateway paymentGateway;

    @Value("${app.jwt.secret:}")
    private String jwtSecret;

    @Value("${app.razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${app.razorpay.key-secret:}")
    private String razorpayKeySecret;

    @Value("${app.razorpay.webhook-secret:}")
    private String razorpayWebhookSecret;

    @Override
    public void run(ApplicationArguments args) {
        if (paymentGateway instanceof MockRazorpayPaymentGateway) {
            throw new IllegalStateException("MockRazorpayPaymentGateway must never be active in production!");
        }
        if (!StringUtils.hasText(jwtSecret) || jwtSecret.length() < 32 || isPlaceholder(jwtSecret)) {
            throw new IllegalStateException("Production JWT_SECRET must be at least 32 characters and non-placeholder");
        }
        if (!StringUtils.hasText(razorpayKeyId) || isPlaceholder(razorpayKeyId)) {
            throw new IllegalStateException("Production RAZORPAY_KEY_ID must be configured");
        }
        if (!StringUtils.hasText(razorpayKeySecret) || isPlaceholder(razorpayKeySecret)) {
            throw new IllegalStateException("Production RAZORPAY_KEY_SECRET must be configured");
        }
        if (!StringUtils.hasText(razorpayWebhookSecret) || isPlaceholder(razorpayWebhookSecret)) {
            throw new IllegalStateException("Production RAZORPAY_WEBHOOK_SECRET must be configured");
        }
    }

    private boolean isPlaceholder(String val) {
        String lower = val.toLowerCase();
        return lower.contains("your-") || lower.contains("your_") || lower.contains("change-this");
    }
}
