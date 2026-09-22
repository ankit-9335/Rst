package com.dalchini.payment.entity;

public enum PaymentStatus {
    CREATED,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    REFUND_INITIATED,
    REFUNDED,
    PARTIALLY_REFUNDED
}
