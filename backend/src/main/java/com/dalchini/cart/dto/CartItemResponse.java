package com.dalchini.cart.dto;

import com.dalchini.food.dto.FoodAddonResponse;
import com.dalchini.food.dto.FoodVariantResponse;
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
public class CartItemResponse {
    private Long id;
    private Long foodId;
    private String foodName;
    private String foodImage;
    private boolean isVegetarian;
    private FoodVariantResponse variant;
    private List<FoodAddonResponse> addons;
    private int quantity;
    private String specialInstructions;
    
    // Derived values
    private BigDecimal unitPrice; // basePrice + variantPrice + addonsPrice
    private BigDecimal totalPrice; // unitPrice * quantity
}
