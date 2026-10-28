package com.dalchini.dashboard.owner.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SalesAnalyticsResponse {
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalRevenue;
    private long totalDeliveredOrders;
    private long totalCancelledOrders;
    private BigDecimal averageOrderValue;
    private List<DailySalesData> dailySales;
    private List<TopSellingItemResponse> topSellingItems;
}
