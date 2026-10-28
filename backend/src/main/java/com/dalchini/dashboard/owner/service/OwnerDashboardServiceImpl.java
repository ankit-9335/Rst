package com.dalchini.dashboard.owner.service;

import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.dashboard.owner.dto.*;
import com.dalchini.food.dto.FoodResponse;
import com.dalchini.food.dto.FoodVariantResponse;
import com.dalchini.food.entity.Food;
import com.dalchini.food.entity.FoodVariant;
import com.dalchini.food.repository.FoodRepository;
import com.dalchini.food.repository.FoodVariantRepository;
import com.dalchini.food.service.FoodService;
import com.dalchini.order.dto.OrderResponse;
import com.dalchini.order.entity.Order;
import com.dalchini.order.entity.OrderStatus;
import com.dalchini.order.repository.OrderItemRepository;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.order.service.OrderService;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OwnerDashboardServiceImpl implements OwnerDashboardService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final RestaurantRepository restaurantRepository;
    private final FoodRepository foodRepository;
    private final FoodVariantRepository foodVariantRepository;
    private final OrderService orderService;
    private final FoodService foodService;

    @Override
    @Transactional(readOnly = true)
    public LiveKitchenBoardResponse getLiveKitchenBoard() {
        List<OrderResponse> pending = orderService.getRestaurantOrders(OrderStatus.PENDING);
        List<OrderResponse> confirmed = orderService.getRestaurantOrders(OrderStatus.CONFIRMED);
        List<OrderResponse> preparing = orderService.getRestaurantOrders(OrderStatus.PREPARING);
        List<OrderResponse> ready = orderService.getRestaurantOrders(OrderStatus.READY_FOR_PICKUP);
        List<OrderResponse> outForDelivery = orderService.getRestaurantOrders(OrderStatus.OUT_FOR_DELIVERY);

        List<OrderResponse> activePreparing = new ArrayList<>(confirmed);
        activePreparing.addAll(preparing);

        long totalActive = pending.size() + activePreparing.size() + ready.size() + outForDelivery.size();

        return LiveKitchenBoardResponse.builder()
                .pendingOrders(pending)
                .preparingOrders(activePreparing)
                .readyOrders(ready)
                .outForDeliveryOrders(outForDelivery)
                .totalActiveOrders(totalActive)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public OwnerDashboardOverview getDashboardOverview() {
        Restaurant restaurant = getRestaurant();
        Long restaurantId = restaurant.getId();

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);

        BigDecimal todayRevenue = orderRepository.sumRevenueByRestaurantAndDateRange(restaurantId, startOfDay, endOfDay);
        if (todayRevenue == null) {
            todayRevenue = BigDecimal.ZERO;
        }

        long todayTotalDelivered = orderRepository.countByRestaurantIdAndStatusAndDeliveredAtBetween(
                restaurantId, OrderStatus.DELIVERED, startOfDay, endOfDay);

        long todayTotalCancelled = orderRepository.countByRestaurantIdAndStatusAndCancelledAtBetween(
                restaurantId, OrderStatus.CANCELLED, startOfDay, endOfDay);

        long pendingCount = orderRepository.countByRestaurantIdAndStatus(restaurantId, OrderStatus.PENDING);
        long confirmedCount = orderRepository.countByRestaurantIdAndStatus(restaurantId, OrderStatus.CONFIRMED);
        long preparingCount = orderRepository.countByRestaurantIdAndStatus(restaurantId, OrderStatus.PREPARING);
        long readyCount = orderRepository.countByRestaurantIdAndStatus(restaurantId, OrderStatus.READY_FOR_PICKUP);
        long outForDeliveryCount = orderRepository.countByRestaurantIdAndStatus(restaurantId, OrderStatus.OUT_FOR_DELIVERY);

        long totalActiveOrders = pendingCount + confirmedCount + preparingCount + readyCount + outForDeliveryCount;

        BigDecimal todayAov = todayTotalDelivered > 0
                ? todayRevenue.divide(BigDecimal.valueOf(todayTotalDelivered), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return OwnerDashboardOverview.builder()
                .todayRevenue(todayRevenue)
                .todayTotalDelivered(todayTotalDelivered)
                .todayTotalCancelled(todayTotalCancelled)
                .currentActiveOrders(totalActiveOrders)
                .todayAverageOrderValue(todayAov)
                .open(restaurant.isOpen())
                .acceptingOrders(restaurant.isAcceptingOrders())
                .restaurantName(restaurant.getName())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public SalesAnalyticsResponse getSalesAnalytics(LocalDate startDate, LocalDate endDate) {
        Restaurant restaurant = getRestaurant();
        Long restaurantId = restaurant.getId();

        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.now();
        LocalDate effectiveStart = startDate != null ? startDate : effectiveEnd.minusDays(30);

        LocalDateTime start = effectiveStart.atStartOfDay();
        LocalDateTime end = effectiveEnd.atTime(LocalTime.MAX);

        BigDecimal totalRevenue = orderRepository.sumRevenueByRestaurantAndDateRange(restaurantId, start, end);
        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        long totalDelivered = orderRepository.countByRestaurantIdAndStatusAndDeliveredAtBetween(
                restaurantId, OrderStatus.DELIVERED, start, end);

        long totalCancelled = orderRepository.countByRestaurantIdAndStatusAndCancelledAtBetween(
                restaurantId, OrderStatus.CANCELLED, start, end);

        BigDecimal aov = totalDelivered > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalDelivered), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Daily breakdown
        List<Order> deliveredOrders = orderRepository.findByRestaurantIdAndDeliveredAtBetweenOrderByDeliveredAtDesc(
                restaurantId, start, end);

        Map<LocalDate, List<Order>> ordersByDate = deliveredOrders.stream()
                .filter(o -> o.getDeliveredAt() != null)
                .collect(Collectors.groupingBy(o -> o.getDeliveredAt().toLocalDate()));

        List<DailySalesData> dailySales = new ArrayList<>();
        LocalDate curr = effectiveStart;
        while (!curr.isAfter(effectiveEnd)) {
            List<Order> dayOrders = ordersByDate.getOrDefault(curr, Collections.emptyList());
            BigDecimal dayRevenue = dayOrders.stream()
                    .map(Order::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            dailySales.add(DailySalesData.builder()
                    .date(curr)
                    .revenue(dayRevenue)
                    .orderCount(dayOrders.size())
                    .build());

            curr = curr.plusDays(1);
        }

        // Top selling items
        List<Object[]> topRows = orderItemRepository.findTopSellingItems(
                restaurantId, start, end, PageRequest.of(0, 10));

        List<TopSellingItemResponse> topSellingItems = topRows.stream().map(row -> {
            String name = (String) row[0];
            Number qty = (Number) row[1];
            BigDecimal rev = (BigDecimal) row[2];
            return TopSellingItemResponse.builder()
                    .foodName(name)
                    .quantitySold(qty != null ? qty.longValue() : 0L)
                    .totalRevenue(rev != null ? rev : BigDecimal.ZERO)
                    .build();
        }).collect(Collectors.toList());

        return SalesAnalyticsResponse.builder()
                .startDate(effectiveStart)
                .endDate(effectiveEnd)
                .totalRevenue(totalRevenue)
                .totalDeliveredOrders(totalDelivered)
                .totalCancelledOrders(totalCancelled)
                .averageOrderValue(aov)
                .dailySales(dailySales)
                .topSellingItems(topSellingItems)
                .build();
    }

    @Override
    @Transactional
    public FoodResponse toggleFoodAvailability(Long foodId, boolean available) {
        Food food = foodRepository.findById(foodId)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found with id: " + foodId));
        food.setAvailable(available);
        foodRepository.save(food);
        return foodService.getFoodById(foodId);
    }

    @Override
    @Transactional
    public FoodVariantResponse toggleVariantAvailability(Long variantId, boolean available) {
        FoodVariant variant = foodVariantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Food variant not found with id: " + variantId));
        variant.setAvailable(available);
        FoodVariant saved = foodVariantRepository.save(variant);

        return FoodVariantResponse.builder()
                .id(saved.getId())
                .name(saved.getName())
                .priceDifference(saved.getPrice())
                .isAvailable(saved.isAvailable())
                .build();
    }

    private Restaurant getRestaurant() {
        return restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant configuration not found"));
    }
}
