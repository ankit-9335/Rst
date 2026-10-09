package com.dalchini.food.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FoodVariantRequest {
    @NotBlank(message = "Name is required")
    private String name;
    
    @NotNull(message = "Price difference is required")
    private BigDecimal priceDifference;
    
    private boolean isAvailable = true;
}
