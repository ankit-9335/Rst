package com.dalchini.order.dto;

import com.dalchini.order.entity.OrderType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderRequest {
    @NotNull(message = "Order type is required (DELIVERY or PICKUP)")
    private OrderType orderType;

    /** Required when orderType = DELIVERY */
    private Long addressId;

    private String couponCode;

    private String specialInstructions;
}
