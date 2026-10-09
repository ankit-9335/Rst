package com.dalchini.cart.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartResponse {
    private Long id;
    
    @Builder.Default
    private List<CartItemResponse> items = new ArrayList<>();
    
    private BigDecimal subtotal; // sum of items total
    private BigDecimal deliveryFee;
    private BigDecimal taxAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    
    // Restaurant info relevant to the cart
    private Long restaurantId;
    private String restaurantName;
    private boolean isRestaurantOpen;
    private boolean isRestaurantAcceptingOrders;
    private BigDecimal minimumOrderAmount;
}
