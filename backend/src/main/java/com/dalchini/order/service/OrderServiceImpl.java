package com.dalchini.order.service;

import com.dalchini.address.entity.Address;
import com.dalchini.address.repository.AddressRepository;
import com.dalchini.cart.entity.Cart;
import com.dalchini.cart.entity.CartItem;
import com.dalchini.cart.entity.CartItemAddon;
import com.dalchini.cart.repository.CartRepository;
import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ForbiddenException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.common.util.MoneyUtil;
import com.dalchini.coupon.entity.Coupon;
import com.dalchini.coupon.entity.CouponUsage;
import com.dalchini.coupon.entity.DiscountType;
import com.dalchini.coupon.repository.CouponRepository;
import com.dalchini.coupon.repository.CouponUsageRepository;
import com.dalchini.order.dto.*;
import com.dalchini.order.entity.*;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.payment.entity.Payment;
import com.dalchini.payment.entity.PaymentStatus;
import com.dalchini.payment.entity.Refund;
import com.dalchini.payment.entity.RefundStatus;
import com.dalchini.payment.gateway.PaymentGateway;
import com.dalchini.payment.repository.PaymentRepository;
import com.dalchini.payment.repository.RefundRepository;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final CouponUsageRepository couponUsageRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final PaymentGateway paymentGateway;
    private final com.dalchini.notification.service.NotificationService notificationService;

    // Valid state transitions: from -> set of allowed next states
    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.PREPARING, OrderStatus.CANCELLED),
            OrderStatus.PREPARING, Set.of(OrderStatus.READY_FOR_PICKUP, OrderStatus.CANCELLED),
            OrderStatus.READY_FOR_PICKUP, Set.of(OrderStatus.PICKED_UP, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED, OrderStatus.CANCELLED),
            OrderStatus.PICKED_UP, Set.of(OrderStatus.DELIVERED),
            OrderStatus.OUT_FOR_DELIVERY, Set.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED)
    );

    @Override
    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        Long userId = getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new BadRequestException("Cart is empty"));

        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        Restaurant restaurant = cart.getRestaurant();
        if (restaurant == null) {
            restaurant = cart.getItems().get(0).getFood().getRestaurant();
        }

        if (!restaurant.isOpen() || !restaurant.isAcceptingOrders()) {
            throw new BadRequestException("Dalchini is currently closed and not accepting orders right now.");
        }

        if (restaurant.getOpeningHours() != null && restaurant.getOpeningHours().contains("\"opening\"")) {
            java.time.LocalTime open = java.time.LocalTime.of(9, 0);
            java.time.LocalTime close = java.time.LocalTime.of(23, 0);
            try {
                com.fasterxml.jackson.databind.JsonNode node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(restaurant.getOpeningHours());
                if (node.has("opening")) open = java.time.LocalTime.parse(node.get("opening").asText());
                if (node.has("closing")) close = java.time.LocalTime.parse(node.get("closing").asText());
            } catch (Exception ignored) {}
            if (!com.dalchini.restaurant.service.RestaurantServiceImpl.isWithinOperatingHours(open, close)) {
                throw new BadRequestException("Dalchini is currently closed. We are open daily from " + open + " to " + close + " IST.");
            }
        }

        // Build delivery address snapshot
        String addressSnapshot = null;
        if (request.getOrderType() == OrderType.DELIVERY) {
            if (request.getAddressId() == null) {
                throw new BadRequestException("Delivery address is required for delivery orders");
            }
            Address address = addressRepository.findByIdAndUserIdAndDeletedAtIsNull(request.getAddressId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
            addressSnapshot = buildAddressSnapshot(address);
        }

        // Calculate totals from cart
        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : cart.getItems()) {
            if (cartItem.getQuantity() <= 0) {
                throw new BadRequestException("Invalid item quantity for " + cartItem.getFood().getName());
            }
            if (!cartItem.getFood().isActive() || !cartItem.getFood().isAvailable()) {
                throw new BadRequestException(cartItem.getFood().getName() + " is no longer available");
            }
            if (cartItem.getFoodVariant() != null &&
                    (!cartItem.getFoodVariant().isActive() || !cartItem.getFoodVariant().isAvailable())) {
                throw new BadRequestException("Selected variant for " + cartItem.getFood().getName() + " is no longer available");
            }
            for (CartItemAddon cia : cartItem.getAddons()) {
                if (!cia.getFoodAddon().isActive() || !cia.getFoodAddon().isAvailable()) {
                    throw new BadRequestException("Addon " + cia.getFoodAddon().getName() + " is no longer available");
                }
            }

            BigDecimal variantPrice = cartItem.getFoodVariant() != null
                    ? cartItem.getFoodVariant().getPrice() : BigDecimal.ZERO;

            BigDecimal addonsTotal = BigDecimal.ZERO;
            for (CartItemAddon cia : cartItem.getAddons()) {
                addonsTotal = addonsTotal.add(cia.getFoodAddon().getPrice());
            }

            BigDecimal discountPct = cartItem.getFood().getDiscountPercent() != null
                    ? cartItem.getFood().getDiscountPercent() : BigDecimal.ZERO;
            BigDecimal effectivePrice = MoneyUtil.calculateItemUnitPrice(
                    cartItem.getFood().getBasePrice(),
                    variantPrice,
                    addonsTotal,
                    discountPct
            );

            BigDecimal itemTotal = effectivePrice.multiply(new BigDecimal(cartItem.getQuantity()));
            subtotal = subtotal.add(itemTotal);

            // Build OrderItem
            OrderItem orderItem = new OrderItem();
            orderItem.setFood(cartItem.getFood());
            orderItem.setFoodNameSnapshot(cartItem.getFood().getName());
            orderItem.setVariantNameSnapshot(
                    cartItem.getFoodVariant() != null ? cartItem.getFoodVariant().getName() : null);
            orderItem.setUnitPriceSnapshot(effectivePrice);
            orderItem.setDiscountPercentSnapshot(discountPct);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setItemTotal(itemTotal);
            orderItem.setSpecialInstructions(cartItem.getSpecialInstructions());

            // Build OrderItemAddons
            List<OrderItemAddon> orderAddons = cartItem.getAddons().stream().map(cia -> {
                OrderItemAddon oia = new OrderItemAddon();
                oia.setOrderItem(orderItem);
                oia.setAddonNameSnapshot(cia.getFoodAddon().getName());
                oia.setAddonPriceSnapshot(cia.getFoodAddon().getPrice());
                return oia;
            }).collect(Collectors.toList());
            orderItem.setAddons(orderAddons);

            orderItems.add(orderItem);
        }

        BigDecimal deliveryFee = request.getOrderType() == OrderType.DELIVERY
                ? restaurant.getDeliveryFee() : BigDecimal.ZERO;

        // Validate minimum order
        if (subtotal.compareTo(restaurant.getMinOrderAmount()) < 0) {
            throw new BadRequestException(
                    "Minimum order amount is ₹" + restaurant.getMinOrderAmount().toPlainString());
        }

        // Apply coupon if provided (F09)
        BigDecimal discountAmount = BigDecimal.ZERO;
        Coupon appliedCoupon = null;
        String couponCodeSnapshot = null;
        if (request.getCouponCode() != null && !request.getCouponCode().trim().isEmpty()) {
            String cleanCode = request.getCouponCode().trim().toUpperCase();
            appliedCoupon = couponRepository.findByCodeAndDeletedAtIsNull(cleanCode)
                    .orElseThrow(() -> new BadRequestException("Invalid coupon code: " + cleanCode));
            LocalDateTime now = LocalDateTime.now();
            if (!appliedCoupon.isActive() || now.isBefore(appliedCoupon.getValidFrom()) || now.isAfter(appliedCoupon.getValidUntil())) {
                throw new BadRequestException("Coupon is inactive or expired");
            }
            if (appliedCoupon.getTotalUsageLimit() != null && appliedCoupon.getTimesUsed() >= appliedCoupon.getTotalUsageLimit()) {
                throw new BadRequestException("Coupon usage limit reached");
            }
            if (appliedCoupon.getMinOrderAmount() != null && subtotal.compareTo(appliedCoupon.getMinOrderAmount()) < 0) {
                throw new BadRequestException("Minimum order amount of ₹" + appliedCoupon.getMinOrderAmount().toPlainString() + " required for this coupon");
            }
            long userUsage = couponUsageRepository.countByCouponIdAndUserId(appliedCoupon.getId(), userId);
            if (userUsage >= appliedCoupon.getPerUserLimit()) {
                throw new BadRequestException("You have already used this coupon the maximum allowed times");
            }
            if (appliedCoupon.getDiscountType() == DiscountType.PERCENTAGE) {
                discountAmount = MoneyUtil.calculateDiscount(subtotal, appliedCoupon.getDiscountValue());
                if (appliedCoupon.getMaxDiscountAmount() != null && discountAmount.compareTo(appliedCoupon.getMaxDiscountAmount()) > 0) {
                    discountAmount = appliedCoupon.getMaxDiscountAmount();
                }
            } else {
                discountAmount = appliedCoupon.getDiscountValue().min(subtotal);
            }
            couponCodeSnapshot = cleanCode;
        }

        BigDecimal discountedSubtotal = subtotal.subtract(discountAmount).max(BigDecimal.ZERO);
        BigDecimal taxAmount = MoneyUtil.calculateTaxComponent(discountedSubtotal, restaurant.getTaxRatePercent());
        BigDecimal totalAmount = discountedSubtotal.add(deliveryFee);

        // Create order
        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());
        order.setStatus(OrderStatus.PENDING);
        order.setOrderType(request.getOrderType());
        order.setDeliveryAddressSnapshot(addressSnapshot);
        order.setSubtotal(subtotal);
        order.setDiscountAmount(discountAmount);
        order.setTaxAmount(taxAmount);
        order.setDeliveryFee(deliveryFee);
        order.setTotalAmount(totalAmount);
        order.setCoupon(appliedCoupon);
        order.setCouponCodeSnapshot(couponCodeSnapshot);
        order.setCouponDiscountSnapshot(appliedCoupon != null ? discountAmount : null);
        order.setSpecialInstructions(com.dalchini.common.util.SanitizationUtil.sanitizeText(request.getSpecialInstructions()));
        order.setPlacedAt(LocalDateTime.now());
        order.setUser(user);
        order.setRestaurant(restaurant);

        // Set items -> order reference
        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        if (appliedCoupon != null) {
            appliedCoupon.setTimesUsed(appliedCoupon.getTimesUsed() + 1);
            couponRepository.save(appliedCoupon);
            couponUsageRepository.save(CouponUsage.builder()
                    .coupon(appliedCoupon)
                    .user(user)
                    .order(savedOrder)
                    .discountApplied(discountAmount)
                    .build());
        }

        // Create initial status history
        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(savedOrder)
                .previousStatus(null)
                .newStatus(OrderStatus.PENDING)
                .changedByRole("CUSTOMER")
                .changedBy(user)
                .notes("Order placed")
                .build();
        savedOrder.getStatusHistory().add(history);
        savedOrder = orderRepository.save(savedOrder);

        // Clear the cart
        cart.getItems().clear();
        cart.setRestaurant(null);
        cartRepository.save(cart);

        notificationService.sendNotification(user, "Order Placed",
                "Your order " + savedOrder.getOrderNumber() + " has been placed successfully.",
                com.dalchini.notification.entity.NotificationType.ORDER_PLACED, "ORDER", savedOrder.getId());
        notificationService.broadcastKitchenOrderUpdate(savedOrder.getId(), savedOrder.getOrderNumber(), "PENDING", "New order placed");

        return mapToResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        // Ensure the user can access this order
        Long userId = getCurrentUserId();
        SecurityUser securityUser = getSecurityUser();
        boolean isOwnerOrAdmin = securityUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER") || a.getAuthority().equals("ROLE_ADMIN"));

        if (!order.getUser().getId().equals(userId) && !isOwnerOrAdmin) {
            throw new ResourceNotFoundException("Order not found");
        }

        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getUserOrders() {
        Long userId = getCurrentUserId();
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getRestaurantOrders(OrderStatus status) {
        Restaurant restaurant = restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        List<Order> orders;
        org.springframework.data.domain.Pageable boundedPage = org.springframework.data.domain.PageRequest.of(0, 200);
        if (status != null) {
            orders = orderRepository.findByRestaurantIdAndStatusOrderByCreatedAtDesc(
                    restaurant.getId(), status, boundedPage).getContent();
        } else {
            orders = orderRepository.findByRestaurantIdOrderByCreatedAtDesc(
                    restaurant.getId(), boundedPage).getContent();
        }

        return orders.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatusUpdateRequest request) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        OrderStatus currentStatus = order.getStatus();
        OrderStatus newStatus = request.getStatus();

        // Validate transition
        Set<OrderStatus> allowed = VALID_TRANSITIONS.get(currentStatus);
        if (allowed == null || !allowed.contains(newStatus)) {
            throw new BadRequestException(
                    "Cannot transition from " + currentStatus + " to " + newStatus);
        }

        OrderStatus previousStatus = order.getStatus();
        order.setStatus(newStatus);

        // Set timestamps
        switch (newStatus) {
            case CONFIRMED -> order.setConfirmedAt(LocalDateTime.now());
            case DELIVERED -> order.setDeliveredAt(LocalDateTime.now());
            case CANCELLED -> order.setCancelledAt(LocalDateTime.now());
            default -> { /* no special timestamp */ }
        }

        SecurityUser securityUser = getSecurityUser();
        User changer = userRepository.findById(securityUser.getId()).orElse(null);

        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .changedByRole(securityUser.getAuthorities().iterator().next().getAuthority())
                .changedBy(changer)
                .notes(request.getNotes())
                .build();
        order.getStatusHistory().add(history);

        Order updatedOrder = orderRepository.save(order);

        notificationService.sendNotification(updatedOrder.getUser(), "Order " + newStatus,
                "Your order " + updatedOrder.getOrderNumber() + " is now " + newStatus,
                com.dalchini.notification.entity.NotificationType.GENERAL, "ORDER", updatedOrder.getId());
        notificationService.pushCustomerOrderUpdate(updatedOrder.getUser().getId(), updatedOrder.getId(),
                updatedOrder.getOrderNumber(), newStatus.name(), "Order status changed to " + newStatus);
        notificationService.broadcastKitchenOrderUpdate(updatedOrder.getId(), updatedOrder.getOrderNumber(),
                newStatus.name(), "Order " + updatedOrder.getOrderNumber() + " status updated to " + newStatus);

        if (newStatus == OrderStatus.READY_FOR_PICKUP) {
            notificationService.broadcastDeliveryQueueUpdate(updatedOrder.getId(), updatedOrder.getOrderNumber(),
                    "READY_FOR_PICKUP", "Order " + updatedOrder.getOrderNumber() + " is ready for pickup");
        }

        return mapToResponse(updatedOrder);
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long orderId, String reason) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        Long userId = getCurrentUserId();
        SecurityUser securityUser = getSecurityUser();
        boolean isOwnerOrAdmin = securityUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER") || a.getAuthority().equals("ROLE_ADMIN"));

        // Ensure the caller is either the order owner or an Owner/Admin
        boolean isOrderOwner = order.getUser().getId().equals(userId);
        if (!isOrderOwner && !isOwnerOrAdmin) {
            throw new ForbiddenException("You are not authorized to cancel this order");
        }

        // Customers can cancel only PENDING orders
        if (isOrderOwner && !isOwnerOrAdmin) {
            if (order.getStatus() != OrderStatus.PENDING) {
                throw new BadRequestException("You can only cancel pending orders. Please contact the restaurant.");
            }
        }

        // Owners/Admins can cancel up to PREPARING
        Set<OrderStatus> cancellableByOwner = Set.of(
                OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PREPARING);
        if (isOwnerOrAdmin && !cancellableByOwner.contains(order.getStatus())) {
            throw new BadRequestException("This order can no longer be cancelled");
        }

        String sanitizedReason = com.dalchini.common.util.SanitizationUtil.sanitizeText(reason);

        // If online payment was already captured, initiate refund atomically with cancellation (F13)
        paymentRepository.findByOrderId(orderId).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.CAPTURED && payment.getRazorpayPaymentId() != null) {
                Optional<Refund> existingRefund = refundRepository.findByOrderId(orderId);
                if (existingRefund.isEmpty()) {
                    Map<String, Object> gatewayRefund = paymentGateway.initiateRefund(
                            payment.getRazorpayPaymentId(),
                            payment.getAmount(),
                            sanitizedReason != null ? sanitizedReason : "Order cancelled"
                    );
                    Object statusObj = gatewayRefund.get("status");
                    String refundStatusStr = statusObj != null ? statusObj.toString() : "pending";
                    if ("failed".equalsIgnoreCase(refundStatusStr)) {
                        throw new com.dalchini.common.exception.PaymentException("Cannot cancel paid order: refund rejected by gateway");
                    }
                    boolean isProcessed = "processed".equalsIgnoreCase(refundStatusStr);
                    Refund refund = Refund.builder()
                            .order(order)
                            .payment(payment)
                            .razorpayRefundId((String) gatewayRefund.get("id"))
                            .amount(payment.getAmount())
                            .status(isProcessed ? RefundStatus.PROCESSED : RefundStatus.INITIATED)
                            .reason(sanitizedReason)
                            .initiatedAt(LocalDateTime.now())
                            .processedAt(isProcessed ? LocalDateTime.now() : null)
                            .build();
                    refundRepository.save(refund);
                    if (isProcessed) {
                        payment.setStatus(PaymentStatus.REFUNDED);
                        paymentRepository.save(payment);
                    }
                }
            }
        });

        OrderStatus previousStatus = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        order.setCancellationReason(sanitizedReason);

        User changer = userRepository.findById(securityUser.getId()).orElse(null);
        order.setCancelledBy(changer);

        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .previousStatus(previousStatus)
                .newStatus(OrderStatus.CANCELLED)
                .changedByRole(securityUser.getAuthorities().iterator().next().getAuthority())
                .changedBy(changer)
                .notes("Cancelled: " + (sanitizedReason != null ? sanitizedReason : "No reason provided"))
                .build();
        order.getStatusHistory().add(history);

        Order cancelledOrder = orderRepository.save(order);

        notificationService.sendNotification(cancelledOrder.getUser(), "Order Cancelled",
                "Your order " + cancelledOrder.getOrderNumber() + " has been cancelled.",
                com.dalchini.notification.entity.NotificationType.ORDER_CANCELLED, "ORDER", cancelledOrder.getId());
        notificationService.pushCustomerOrderUpdate(cancelledOrder.getUser().getId(), cancelledOrder.getId(),
                cancelledOrder.getOrderNumber(), "CANCELLED", "Order cancelled: " + (sanitizedReason != null ? sanitizedReason : ""));
        notificationService.broadcastKitchenOrderUpdate(cancelledOrder.getId(), cancelledOrder.getOrderNumber(),
                "CANCELLED", "Order " + cancelledOrder.getOrderNumber() + " was cancelled");

        return mapToResponse(cancelledOrder);
    }

    // --- Helpers ---

    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis() + "-" + 
                UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }

    private String buildAddressSnapshot(Address address) {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("label", address.getLabel() != null ? address.getLabel() : "");
        snapshot.put("recipientName", address.getRecipientName() != null ? address.getRecipientName() : "");
        snapshot.put("phone", address.getPhone() != null ? address.getPhone() : "");
        snapshot.put("addressLine1", address.getAddressLine1() != null ? address.getAddressLine1() : "");
        snapshot.put("addressLine2", address.getAddressLine2() != null ? address.getAddressLine2() : "");
        snapshot.put("area", address.getArea() != null ? address.getArea() : "");
        snapshot.put("city", address.getCity() != null ? address.getCity() : "");
        snapshot.put("state", address.getState() != null ? address.getState() : "");
        snapshot.put("postalCode", address.getPostalCode() != null ? address.getPostalCode() : "");
        snapshot.put("landmark", address.getLandmark() != null ? address.getLandmark() : "");
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(snapshot);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String nullSafe(String val) {
        return val != null ? val.replace("\"", "\\\"") : "";
    }

    private Long getCurrentUserId() {
        return getSecurityUser().getId();
    }

    private SecurityUser getSecurityUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof SecurityUser) {
            return (SecurityUser) principal;
        }
        throw new IllegalStateException("User not authenticated");
    }

    private OrderResponse mapToResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream().map(item ->
                OrderItemResponse.builder()
                        .id(item.getId())
                        .foodId(item.getFood().getId())
                        .foodName(item.getFoodNameSnapshot())
                        .variantName(item.getVariantNameSnapshot())
                        .unitPrice(item.getUnitPriceSnapshot())
                        .discountPercent(item.getDiscountPercentSnapshot())
                        .quantity(item.getQuantity())
                        .itemTotal(item.getItemTotal())
                        .specialInstructions(item.getSpecialInstructions())
                        .addons(item.getAddons().stream().map(oia ->
                                OrderItemAddonResponse.builder()
                                        .id(oia.getId())
                                        .name(oia.getAddonNameSnapshot())
                                        .price(oia.getAddonPriceSnapshot())
                                        .build()
                        ).collect(Collectors.toList()))
                        .build()
        ).collect(Collectors.toList());

        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .status(order.getStatus())
                .orderType(order.getOrderType())
                .subtotal(order.getSubtotal())
                .discountAmount(order.getDiscountAmount())
                .taxAmount(order.getTaxAmount())
                .deliveryFee(order.getDeliveryFee())
                .totalAmount(order.getTotalAmount())
                .specialInstructions(order.getSpecialInstructions())
                .deliveryAddressSnapshot(order.getDeliveryAddressSnapshot())
                .couponCode(order.getCouponCodeSnapshot())
                .couponDiscount(order.getCouponDiscountSnapshot())
                .cancellationReason(order.getCancellationReason())
                .placedAt(order.getPlacedAt())
                .confirmedAt(order.getConfirmedAt())
                .estimatedDeliveryTime(order.getEstimatedDeliveryTime())
                .deliveredAt(order.getDeliveredAt())
                .cancelledAt(order.getCancelledAt())
                .restaurantId(order.getRestaurant().getId())
                .restaurantName(order.getRestaurant().getName())
                .items(items)
                .build();
    }
}
