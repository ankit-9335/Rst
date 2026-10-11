package com.dalchini.order.service;

import com.dalchini.order.dto.OrderRequest;
import com.dalchini.order.dto.OrderResponse;
import com.dalchini.order.dto.OrderStatusUpdateRequest;
import com.dalchini.order.entity.OrderStatus;

import java.util.List;

public interface OrderService {
    OrderResponse createOrder(OrderRequest request);
    OrderResponse getOrderById(Long id);
    List<OrderResponse> getUserOrders();
    List<OrderResponse> getRestaurantOrders(OrderStatus status);
    OrderResponse updateOrderStatus(Long orderId, OrderStatusUpdateRequest request);
    OrderResponse cancelOrder(Long orderId, String reason);
}
