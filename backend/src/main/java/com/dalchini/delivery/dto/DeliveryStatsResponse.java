package com.dalchini.delivery.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryStatsResponse {
    private long totalCompleted;
    private long todayCompleted;
    private BigDecimal todayEarnings;
    private BigDecimal totalEarnings;
    private boolean activeDeliveryInProgress;
}
