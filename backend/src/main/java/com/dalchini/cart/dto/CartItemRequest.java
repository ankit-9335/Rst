package com.dalchini.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemRequest {
    @NotNull(message = "Food ID is required")
    private Long foodId;

    private Long variantId;

    @Builder.Default
    private List<Long> addonIds = new ArrayList<>();

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity = 1;

    private String specialInstructions;
}
