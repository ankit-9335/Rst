package com.dalchini.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitingServiceTest {

    private RateLimitingService rateLimitingService;

    @BeforeEach
    void setUp() {
        rateLimitingService = new RateLimitingService();
    }

    @Test
    @DisplayName("tryConsumeLogin allows up to 5 attempts then rejects")
    void testLoginRateLimit() {
        String key = "test@example.com";
        for (int i = 0; i < 5; i++) {
            assertThat(rateLimitingService.tryConsumeLogin(key))
                    .as("Login attempt " + (i + 1) + " should be allowed")
                    .isTrue();
        }
        assertThat(rateLimitingService.tryConsumeLogin(key))
                .as("6th attempt should exceed bucket capacity")
                .isFalse();
    }

    @Test
    @DisplayName("tryConsumeRegister allows up to 10 attempts then rejects")
    void testRegisterRateLimit() {
        String key = "newuser@example.com";
        for (int i = 0; i < 10; i++) {
            assertThat(rateLimitingService.tryConsumeRegister(key))
                    .as("Registration attempt " + (i + 1) + " should be allowed")
                    .isTrue();
        }
        assertThat(rateLimitingService.tryConsumeRegister(key))
                .as("11th attempt should exceed capacity")
                .isFalse();
    }

    @Test
    @DisplayName("tryConsumeForgotPassword allows up to 3 attempts then rejects")
    void testForgotPasswordRateLimit() {
        String key = "forgot@example.com";
        for (int i = 0; i < 3; i++) {
            assertThat(rateLimitingService.tryConsumeForgotPassword(key)).isTrue();
        }
        assertThat(rateLimitingService.tryConsumeForgotPassword(key)).isFalse();
    }

    @Test
    @DisplayName("tryConsumePayment allows up to 15 attempts per orderId")
    void testPaymentRateLimit() {
        String orderId = "order-999";
        for (int i = 0; i < 15; i++) {
            assertThat(rateLimitingService.tryConsumePayment(orderId)).isTrue();
        }
        assertThat(rateLimitingService.tryConsumePayment(orderId)).isFalse();
    }

    @Test
    @DisplayName("Different keys have independent buckets")
    void testIndependentBuckets() {
        String key1 = "user1@example.com";
        String key2 = "user2@example.com";

        for (int i = 0; i < 5; i++) {
            rateLimitingService.tryConsumeLogin(key1);
        }

        assertThat(rateLimitingService.tryConsumeLogin(key1)).isFalse();
        assertThat(rateLimitingService.tryConsumeLogin(key2)).isTrue();
    }
}
