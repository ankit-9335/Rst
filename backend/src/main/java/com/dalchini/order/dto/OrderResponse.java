package com.dalchini.order.dto;

import com.dalchini.order.entity.OrderStatus;
import com.dalchini.order.entity.OrderType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private Long id;
    private String orderNumber;
    private OrderStatus status;
    private OrderType orderType;

    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private BigDecimal taxAmount;
    private BigDecimal deliveryFee;
    private BigDecimal totalAmount;

    private String specialInstructions;
    private String deliveryAddressSnapshot;

    private String couponCode;
    private BigDecimal couponDiscount;

    private String cancellationReason;

    private LocalDateTime placedAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime estimatedDeliveryTime;
    private LocalDateTime deliveredAt;
    private LocalDateTime cancelledAt;

    private Long restaurantId;
    private String restaurantName;

    private List<OrderItemResponse> items;
}
