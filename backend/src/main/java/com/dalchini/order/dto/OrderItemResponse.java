package com.dalchini.order.dto;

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
public class OrderItemResponse {
    private Long id;
    private Long foodId;
    private String foodName;
    private String variantName;
    private BigDecimal unitPrice;
    private BigDecimal discountPercent;
    private int quantity;
    private BigDecimal itemTotal;
    private String specialInstructions;
    private List<OrderItemAddonResponse> addons;
}
