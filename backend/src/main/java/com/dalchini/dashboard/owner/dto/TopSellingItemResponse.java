package com.dalchini.dashboard.owner.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopSellingItemResponse {
    private String foodName;
    private long quantitySold;
    private BigDecimal totalRevenue;
}
