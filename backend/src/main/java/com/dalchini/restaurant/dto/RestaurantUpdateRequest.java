package com.dalchini.restaurant.dto;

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
public class RestaurantUpdateRequest {
    @NotBlank(message = "Name is required")
    private String name;

    private String description;
    
    @NotBlank(message = "Address is required")
    private String address;
    
    @NotBlank(message = "Phone is required")
    private String phone;
    
    private String email;
    
    private boolean open;
    
    private boolean acceptingOrders;
    
    private LocalTime openingTime;
    
    private LocalTime closingTime;

    @NotNull(message = "Minimum order amount is required")
    @DecimalMin(value = "0.0", message = "Minimum order amount cannot be negative")
    private BigDecimal minimumOrderAmount;

    @NotNull(message = "Base delivery fee is required")
    @DecimalMin(value = "0.0", message = "Base delivery fee cannot be negative")
    private BigDecimal baseDeliveryFee;

    @NotNull(message = "Tax rate is required")
    @DecimalMin(value = "0.0", message = "Tax rate cannot be negative")
    private BigDecimal taxRate;

    @NotNull(message = "Packaging charge is required")
    @DecimalMin(value = "0.0", message = "Packaging charge cannot be negative")
    private BigDecimal packagingCharge;
}
