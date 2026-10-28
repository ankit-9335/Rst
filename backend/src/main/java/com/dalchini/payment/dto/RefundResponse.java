package com.dalchini.payment.dto;

import com.dalchini.payment.entity.RefundStatus;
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
public class RefundResponse {
    private Long id;
    private Long orderId;
    private String razorpayRefundId;
    private BigDecimal amount;
    private RefundStatus status;
    private String reason;
    private LocalDateTime initiatedAt;
    private LocalDateTime processedAt;
}
