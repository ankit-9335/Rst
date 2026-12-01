package com.dalchini.order.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.common.util.MoneyUtil;
import com.dalchini.common.util.SanitizationUtil;
import com.dalchini.food.entity.Food;
import com.dalchini.food.repository.FoodRepository;
import com.dalchini.order.dto.OrderItemResponse;
import com.dalchini.order.dto.OrderResponse;
import com.dalchini.order.dto.OrderStatusUpdateRequest;
import com.dalchini.order.dto.StaffOrderRequest;
import com.dalchini.order.entity.*;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.order.service.OrderService;
import com.dalchini.payment.entity.Payment;
import com.dalchini.payment.entity.PaymentStatus;
import com.dalchini.payment.repository.PaymentRepository;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/staff/orders")
@PreAuthorize("hasAnyRole('STAFF', 'OWNER', 'ADMIN')")
@RequiredArgsConstructor
public class StaffOrderController {

    private final OrderRepository orderRepository;
    private final FoodRepository foodRepository;
    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;
    private final OrderService orderService;
    private final PaymentRepository paymentRepository;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ApiResponse<OrderResponse> createDineInOrder(@Valid @RequestBody StaffOrderRequest request) {
        SecurityUser securityUser = (SecurityUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User staffUser = userRepository.findById(securityUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Staff user not found"));

        Restaurant restaurant = restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant configuration not found"));

        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (StaffOrderRequest.StaffOrderItemRequest reqItem : request.getItems()) {
            Food food = foodRepository.findById(reqItem.getFoodId())
                    .orElseThrow(() -> new ResourceNotFoundException("Food item not found: " + reqItem.getFoodId()));
            if (!food.isActive() || !food.isAvailable()) {
                throw new BadRequestException(food.getName() + " is currently unavailable");
            }
            BigDecimal discountPct = food.getDiscountPercent() != null ? food.getDiscountPercent() : BigDecimal.ZERO;
            BigDecimal unitPrice = MoneyUtil.applyDiscount(food.getBasePrice(), discountPct);
            BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(reqItem.getQuantity()));
            subtotal = subtotal.add(itemTotal);

            OrderItem item = new OrderItem();
            item.setFood(food);
            item.setFoodNameSnapshot(food.getName());
            item.setUnitPriceSnapshot(unitPrice);
            item.setDiscountPercentSnapshot(discountPct);
            item.setQuantity(reqItem.getQuantity());
            item.setItemTotal(itemTotal);
            orderItems.add(item);
        }

        BigDecimal taxAmount = MoneyUtil.calculateTaxComponent(subtotal, restaurant.getTaxRatePercent());
        String tableInfoJson = String.format(
                "{\"tableNumber\":\"%s\",\"guestName\":\"%s\",\"guestPhone\":\"%s\"}",
                escapeJson(request.getTableNumber()),
                escapeJson(request.getCustomerName() != null ? request.getCustomerName() : "Walk-in Guest"),
                escapeJson(request.getCustomerPhone() != null ? request.getCustomerPhone() : "")
        );

        Order order = new Order();
        order.setOrderNumber("TBL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setStatus(OrderStatus.CONFIRMED);
        order.setOrderType(OrderType.DINE_IN);
        order.setDeliveryAddressSnapshot(tableInfoJson);
        order.setSubtotal(subtotal);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setTaxAmount(taxAmount);
        order.setDeliveryFee(BigDecimal.ZERO);
        order.setTotalAmount(subtotal);
        order.setSpecialInstructions(SanitizationUtil.sanitizeText(request.getSpecialInstructions()));
        order.setPlacedAt(LocalDateTime.now());
        order.setConfirmedAt(LocalDateTime.now());
        order.setUser(staffUser);
        order.setRestaurant(restaurant);

        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        order.setItems(orderItems);

        Order saved = orderRepository.save(order);
        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(saved)
                .previousStatus(null)
                .newStatus(OrderStatus.CONFIRMED)
                .changedByRole(staffUser.getRole().name())
                .changedBy(staffUser)
                .notes("Dine-in order taken for " + request.getTableNumber())
                .build();
        saved.getStatusHistory().add(history);
        saved = orderRepository.save(saved);

        List<OrderItemResponse> itemResponses = saved.getItems().stream()
                .map(i -> OrderItemResponse.builder()
                        .id(i.getId())
                        .foodId(i.getFood() != null ? i.getFood().getId() : null)
                        .foodName(i.getFoodNameSnapshot())
                        .unitPrice(i.getUnitPriceSnapshot())
                        .quantity(i.getQuantity())
                        .itemTotal(i.getItemTotal())
                        .build())
                .toList();

        OrderResponse response = OrderResponse.builder()
                .id(saved.getId())
                .orderNumber(saved.getOrderNumber())
                .status(saved.getStatus())
                .orderType(saved.getOrderType())
                .subtotal(saved.getSubtotal())
                .discountAmount(saved.getDiscountAmount())
                .taxAmount(saved.getTaxAmount())
                .deliveryFee(saved.getDeliveryFee())
                .totalAmount(saved.getTotalAmount())
                .specialInstructions(saved.getSpecialInstructions())
                .deliveryAddressSnapshot(saved.getDeliveryAddressSnapshot())
                .placedAt(saved.getPlacedAt())
                .confirmedAt(saved.getConfirmedAt())
                .restaurantId(restaurant.getId())
                .restaurantName(restaurant.getName())
                .items(itemResponses)
                .build();

        return ApiResponse.success(response, "Dine-in order placed for " + request.getTableNumber());
    }

    @GetMapping
    public ApiResponse<List<OrderResponse>> getRestaurantOrders(@RequestParam(required = false) OrderStatus status) {
        return ApiResponse.success(orderService.getRestaurantOrders(status));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<OrderResponse> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrderStatusUpdateRequest request) {
        return ApiResponse.success(orderService.updateOrderStatus(id, request), "Order status updated");
    }

    @PostMapping("/{id}/record-payment")
    @Transactional
    public ApiResponse<String> recordPayment(
            @PathVariable Long id,
            @RequestParam(defaultValue = "CASH") String method) {
        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        Restaurant staffRestaurant = restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant configuration not found"));
        if (order.getRestaurant() == null || !order.getRestaurant().getId().equals(staffRestaurant.getId())) {
            throw new ResourceNotFoundException("Order not found");
        }
        if (order.getOrderType() != OrderType.DINE_IN) {
            throw new BadRequestException("POS tender recording is only allowed for DINE_IN orders");
        }
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new BadRequestException("Order must be marked served before recording POS payment");
        }

        Optional<Payment> existingPayment = paymentRepository.findByOrderId(id);
        if (existingPayment.isPresent()) {
            Payment ep = existingPayment.get();
            if (ep.getRazorpayOrderId() != null) {
                throw new BadRequestException("Online gateway payment already exists for this order");
            }
            if (ep.getStatus() == PaymentStatus.CAPTURED) {
                throw new BadRequestException("Payment already recorded for this order");
            }
        }

        String normalizedMethod = method.trim().toUpperCase();
        if (!normalizedMethod.equals("CASH") && !normalizedMethod.equals("UPI") && !normalizedMethod.equals("CARD")) {
            throw new BadRequestException("Invalid payment method. Allowed: CASH, UPI, CARD");
        }

        Payment payment = existingPayment.orElseGet(Payment::new);
        payment.setOrder(order);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setMethod(normalizedMethod);
        payment.setPaidAt(LocalDateTime.now());
        paymentRepository.save(payment);

        return ApiResponse.success(normalizedMethod, "Payment recorded via " + normalizedMethod);
    }

    private String escapeJson(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
