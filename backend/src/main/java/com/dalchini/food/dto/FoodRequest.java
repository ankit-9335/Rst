package com.dalchini.food.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FoodRequest {
    @NotBlank(message = "Name is required")
    private String name;
    
    private String description;
    
    @NotNull(message = "Base price is required")
    @DecimalMin(value = "0.0", message = "Base price cannot be negative")
    private BigDecimal basePrice;
    
    @DecimalMin(value = "0.0", message = "Discount cannot be negative")
    private BigDecimal discountPercent = BigDecimal.ZERO;
    
    @NotNull(message = "Category ID is required")
    private Long categoryId;
    
    private boolean isVegetarian = true;
    private boolean isAvailable = true;
    private Integer preparationTimeMinutes = 15;
    private int sortOrder = 0;
    private boolean isActive = true;
}
