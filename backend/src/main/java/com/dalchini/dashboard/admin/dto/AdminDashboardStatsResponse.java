package com.dalchini.dashboard.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardStatsResponse {
    private long totalUsers;
    private long totalCustomers;
    private long totalDeliveryPartners;
    private long totalOwners;
    private long totalAdmins;

    private long totalOrders;
    private long totalDeliveredOrders;
    private long totalCancelledOrders;
    private long activeOrders;

    private BigDecimal totalPlatformRevenue;
    private BigDecimal overallAverageOrderValue;
}
