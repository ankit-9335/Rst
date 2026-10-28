package com.dalchini.delivery.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.delivery.dto.DeliveryAssignmentResponse;
import com.dalchini.delivery.dto.DeliveryPartnerResponse;
import com.dalchini.delivery.dto.DeliveryPartnerUpdateRequest;
import com.dalchini.delivery.dto.DeliveryStatsResponse;
import com.dalchini.delivery.service.DeliveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/delivery")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;

    @GetMapping("/profile")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<DeliveryPartnerResponse> getMyProfile() {
        return ApiResponse.success(deliveryService.getMyProfile());
    }

    @PutMapping("/profile")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<DeliveryPartnerResponse> updateProfile(@Valid @RequestBody DeliveryPartnerUpdateRequest request) {
        return ApiResponse.success(deliveryService.updateProfile(request), "Profile updated successfully");
    }

    @PatchMapping("/availability")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<DeliveryPartnerResponse> toggleAvailability(@RequestParam boolean available) {
        return ApiResponse.success(deliveryService.toggleAvailability(available), "Availability updated");
    }

    @GetMapping("/available-orders")
    @PreAuthorize("hasAnyRole('DELIVERY_PARTNER', 'OWNER', 'ADMIN')")
    public ApiResponse<List<DeliveryAssignmentResponse>> getAvailableOrders() {
        return ApiResponse.success(deliveryService.getAvailableOrders());
    }

    @PostMapping("/orders/{orderId}/claim")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<DeliveryAssignmentResponse> claimOrder(@PathVariable Long orderId) {
        return ApiResponse.success(deliveryService.claimOrder(orderId), "Order claimed successfully");
    }

    @PatchMapping("/orders/{orderId}/pickup")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<DeliveryAssignmentResponse> markPickedUp(@PathVariable Long orderId) {
        return ApiResponse.success(deliveryService.markPickedUp(orderId), "Order marked as picked up");
    }

    @PatchMapping("/orders/{orderId}/deliver")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<DeliveryAssignmentResponse> markDelivered(
            @PathVariable Long orderId,
            @RequestParam(required = false) String notes) {
        return ApiResponse.success(deliveryService.markDelivered(orderId, notes), "Order marked as delivered");
    }

    @GetMapping("/active")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<DeliveryAssignmentResponse> getActiveDelivery() {
        return ApiResponse.success(deliveryService.getActiveDelivery());
    }

    @GetMapping("/history")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<List<DeliveryAssignmentResponse>> getDeliveryHistory() {
        return ApiResponse.success(deliveryService.getDeliveryHistory());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ApiResponse<DeliveryStatsResponse> getDeliveryStats() {
        return ApiResponse.success(deliveryService.getDeliveryStats());
    }

    @PostMapping("/orders/{orderId}/assign")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<DeliveryAssignmentResponse> assignOrderToPartner(
            @PathVariable Long orderId,
            @RequestParam Long partnerId) {
        return ApiResponse.success(deliveryService.assignOrderToPartner(orderId, partnerId), "Order assigned successfully");
    }
}
