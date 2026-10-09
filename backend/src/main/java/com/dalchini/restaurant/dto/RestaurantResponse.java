package com.dalchini.restaurant.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RestaurantResponse {
    private Long id;
    private String name;
    private String description;
    private String address;
    private String phone;
    private String email;
    private boolean open;
    private boolean acceptingOrders;
    private LocalTime openingTime;
    private LocalTime closingTime;
    private BigDecimal minimumOrderAmount;
    private BigDecimal baseDeliveryFee;
    private BigDecimal taxRate;
    private BigDecimal packagingCharge;
}
