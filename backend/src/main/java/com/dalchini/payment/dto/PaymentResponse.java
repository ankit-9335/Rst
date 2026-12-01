package com.dalchini.payment.dto;

import com.dalchini.payment.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String razorpayKeyId;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private String method;
    private String failureReason;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
}
