package com.dalchini.delivery.dto;

import com.dalchini.delivery.entity.DeliveryAssignmentStatus;
import com.dalchini.order.entity.OrderStatus;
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
public class DeliveryAssignmentResponse {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private DeliveryAssignmentStatus assignmentStatus;
    private OrderStatus orderStatus;

    private LocalDateTime assignedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime pickedUpAt;
    private LocalDateTime deliveredAt;
    private String notes;

    private BigDecimal totalAmount;
    private BigDecimal deliveryFee;
    private String deliveryAddressSnapshot;

    private String customerName;
    private String customerPhone;

    private String restaurantName;
    private String restaurantAddress;
    private String restaurantPhone;

    private Long deliveryPartnerId;
    private String deliveryPartnerName;
}
