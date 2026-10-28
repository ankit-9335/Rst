package com.dalchini.dashboard.owner.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.dashboard.owner.dto.LiveKitchenBoardResponse;
import com.dalchini.dashboard.owner.dto.OwnerDashboardOverview;
import com.dalchini.dashboard.owner.dto.SalesAnalyticsResponse;
import com.dalchini.dashboard.owner.service.OwnerDashboardService;
import com.dalchini.food.dto.FoodResponse;
import com.dalchini.food.dto.FoodVariantResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/owner")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
public class OwnerDashboardController {

    private final OwnerDashboardService ownerDashboardService;

    @GetMapping("/live-board")
    public ApiResponse<LiveKitchenBoardResponse> getLiveKitchenBoard() {
        return ApiResponse.success(ownerDashboardService.getLiveKitchenBoard());
    }

    @GetMapping("/overview")
    public ApiResponse<OwnerDashboardOverview> getDashboardOverview() {
        return ApiResponse.success(ownerDashboardService.getDashboardOverview());
    }

    @GetMapping("/analytics")
    public ApiResponse<SalesAnalyticsResponse> getSalesAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(ownerDashboardService.getSalesAnalytics(startDate, endDate));
    }

    @PatchMapping("/foods/{id}/availability")
    public ApiResponse<FoodResponse> toggleFoodAvailability(
            @PathVariable Long id,
            @RequestParam boolean available) {
        return ApiResponse.success(ownerDashboardService.toggleFoodAvailability(id, available), "Food availability updated");
    }

    @PatchMapping("/variants/{id}/availability")
    public ApiResponse<FoodVariantResponse> toggleVariantAvailability(
            @PathVariable Long id,
            @RequestParam boolean available) {
        return ApiResponse.success(ownerDashboardService.toggleVariantAvailability(id, available), "Variant availability updated");
    }
}
