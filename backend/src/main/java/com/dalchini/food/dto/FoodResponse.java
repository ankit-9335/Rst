package com.dalchini.food.dto;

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
public class FoodResponse {
    private Long id;
    private String name;
    private String description;
    private BigDecimal basePrice;
    private BigDecimal discountPercent;
    private String imagePublicId; // or image URL
    private boolean isVegetarian;
    private boolean isAvailable;
    private Integer preparationTimeMinutes;
    private int sortOrder;
    private boolean isActive;
    
    // Summary info
    private Long categoryId;
    private String categoryName;
    
    private List<FoodVariantResponse> variants;
    private List<FoodAddonResponse> addons;
}
