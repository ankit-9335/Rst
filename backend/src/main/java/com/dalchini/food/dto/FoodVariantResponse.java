package com.dalchini.food.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FoodVariantResponse {
    private Long id;
    private String name;
    private BigDecimal priceDifference;
    private boolean isAvailable;
}
