package com.dalchini.restaurant.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.restaurant.dto.RestaurantResponse;
import com.dalchini.restaurant.dto.RestaurantUpdateRequest;
import com.dalchini.restaurant.service.RestaurantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/restaurant")
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService restaurantService;

    @GetMapping
    public ApiResponse<RestaurantResponse> getRestaurant() {
        return ApiResponse.success(restaurantService.getRestaurant());
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<RestaurantResponse> updateRestaurant(@Valid @RequestBody RestaurantUpdateRequest request) {
        return ApiResponse.success(restaurantService.updateRestaurant(request), "Restaurant updated successfully");
    }

    @PatchMapping("/status")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<RestaurantResponse> toggleStatus(@RequestParam boolean open) {
        return ApiResponse.success(restaurantService.toggleStoreStatus(open), "Store status updated");
    }

    @PatchMapping("/orders-status")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<RestaurantResponse> toggleOrderAcceptance(@RequestParam boolean accepting) {
        return ApiResponse.success(restaurantService.toggleOrderAcceptance(accepting), "Order acceptance status updated");
    }
}
