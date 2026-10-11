package com.dalchini.order.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.order.dto.OrderRequest;
import com.dalchini.order.dto.OrderResponse;
import com.dalchini.order.dto.OrderStatusUpdateRequest;
import com.dalchini.order.entity.OrderStatus;
import com.dalchini.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /** Customer places a new order from their cart */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
        return ApiResponse.success(orderService.createOrder(request), "Order placed successfully");
    }

    /** Customer views a specific order */
    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> getOrderById(@PathVariable Long id) {
        return ApiResponse.success(orderService.getOrderById(id));
    }

    /** Customer lists all their orders */
    @GetMapping("/my")
    public ApiResponse<List<OrderResponse>> getUserOrders() {
        return ApiResponse.success(orderService.getUserOrders());
    }

    /** Owner/Admin lists restaurant orders, optionally filtered by status */
    @GetMapping("/restaurant")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<List<OrderResponse>> getRestaurantOrders(
            @RequestParam(required = false) OrderStatus status) {
        return ApiResponse.success(orderService.getRestaurantOrders(status));
    }

    /** Owner/Admin updates order status (CONFIRMED, PREPARING, READY, etc.) */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'DELIVERY_PARTNER')")
    public ApiResponse<OrderResponse> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrderStatusUpdateRequest request) {
        return ApiResponse.success(orderService.updateOrderStatus(id, request), "Order status updated");
    }

    /** Cancel an order */
    @PatchMapping("/{id}/cancel")
    public ApiResponse<OrderResponse> cancelOrder(
            @PathVariable Long id,
            @RequestParam(required = false) String reason) {
        return ApiResponse.success(orderService.cancelOrder(id, reason), "Order cancelled");
    }
}
