package com.dalchini.dashboard.owner.dto;

import com.dalchini.order.dto.OrderResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveKitchenBoardResponse {
    private List<OrderResponse> pendingOrders;
    private List<OrderResponse> preparingOrders;
    private List<OrderResponse> readyOrders;
    private List<OrderResponse> outForDeliveryOrders;
    private long totalActiveOrders;
}
