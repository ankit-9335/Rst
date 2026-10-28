package com.dalchini.dashboard.owner.service;

import com.dalchini.dashboard.owner.dto.LiveKitchenBoardResponse;
import com.dalchini.dashboard.owner.dto.OwnerDashboardOverview;
import com.dalchini.dashboard.owner.dto.SalesAnalyticsResponse;
import com.dalchini.food.dto.FoodResponse;
import com.dalchini.food.dto.FoodVariantResponse;

import java.time.LocalDate;

public interface OwnerDashboardService {
    LiveKitchenBoardResponse getLiveKitchenBoard();
    OwnerDashboardOverview getDashboardOverview();
    SalesAnalyticsResponse getSalesAnalytics(LocalDate startDate, LocalDate endDate);
    FoodResponse toggleFoodAvailability(Long foodId, boolean available);
    FoodVariantResponse toggleVariantAvailability(Long variantId, boolean available);
}
