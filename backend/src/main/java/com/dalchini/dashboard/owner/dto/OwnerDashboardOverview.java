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
public class OwnerDashboardOverview {
    private BigDecimal todayRevenue;
    private long todayTotalDelivered;
    private long todayTotalCancelled;
    private long currentActiveOrders;
    private BigDecimal todayAverageOrderValue;
    private boolean open;
    private boolean acceptingOrders;
    private String restaurantName;
}
