package com.dalchini.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitingService {

    private final Map<String, Bucket> loginBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> forgotPasswordBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> registerBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> paymentBuckets = new ConcurrentHashMap<>();

    private Bucket createLoginBucket() {
        // 5 requests per 15 minutes
        Bandwidth limit = Bandwidth.builder()
                .capacity(5)
                .refillGreedy(5, Duration.ofMinutes(15))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private Bucket createForgotPasswordBucket() {
        // 3 requests per 15 minutes
        Bandwidth limit = Bandwidth.builder()
                .capacity(3)
                .refillGreedy(3, Duration.ofMinutes(15))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private Bucket createRegisterBucket() {
        // 10 registrations per hour
        Bandwidth limit = Bandwidth.builder()
                .capacity(10)
                .refillGreedy(10, Duration.ofHours(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private Bucket createPaymentBucket() {
        // 15 payment attempts per 10 minutes
        Bandwidth limit = Bandwidth.builder()
                .capacity(15)
                .refillGreedy(15, Duration.ofMinutes(10))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    public boolean tryConsumeLogin(String key) {
        Bucket bucket = loginBuckets.computeIfAbsent(key, k -> createLoginBucket());
        return bucket.tryConsume(1);
    }

    public boolean tryConsumeForgotPassword(String key) {
        Bucket bucket = forgotPasswordBuckets.computeIfAbsent(key, k -> createForgotPasswordBucket());
        return bucket.tryConsume(1);
    }

    public boolean tryConsumeRegister(String key) {
        Bucket bucket = registerBuckets.computeIfAbsent(key, k -> createRegisterBucket());
        return bucket.tryConsume(1);
    }

    public boolean tryConsumePayment(String key) {
        Bucket bucket = paymentBuckets.computeIfAbsent(key, k -> createPaymentBucket());
        return bucket.tryConsume(1);
    }
}
