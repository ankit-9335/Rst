package com.dalchini.delivery.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryPartnerResponse {
    private Long id;
    private Long userId;
    private String name;
    private String phone;
    private String vehicleType;
    private String vehicleNumber;
    private boolean available;
    private boolean active;
    private long totalCompletedDeliveries;
    private long todayCompletedDeliveries;
    private boolean hasActiveDelivery;
}
