package com.dalchini.delivery.service;

import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.delivery.dto.DeliveryAssignmentResponse;
import com.dalchini.delivery.dto.DeliveryPartnerResponse;
import com.dalchini.delivery.dto.DeliveryPartnerUpdateRequest;
import com.dalchini.delivery.dto.DeliveryStatsResponse;
import com.dalchini.delivery.entity.DeliveryAssignment;
import com.dalchini.delivery.entity.DeliveryAssignmentStatus;
import com.dalchini.delivery.entity.DeliveryPartner;
import com.dalchini.delivery.repository.DeliveryAssignmentRepository;
import com.dalchini.delivery.repository.DeliveryPartnerRepository;
import com.dalchini.order.entity.Order;
import com.dalchini.order.entity.OrderStatus;
import com.dalchini.order.entity.OrderStatusHistory;
import com.dalchini.order.entity.OrderType;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final DeliveryAssignmentRepository deliveryAssignmentRepository;
    private final OrderRepository orderRepository;
    private final com.dalchini.notification.service.NotificationService notificationService;

    private static final List<DeliveryAssignmentStatus> ACTIVE_STATUSES = List.of(
            DeliveryAssignmentStatus.ASSIGNED,
            DeliveryAssignmentStatus.ACCEPTED,
            DeliveryAssignmentStatus.PICKED_UP
    );

    @Override
    @Transactional(readOnly = true)
    public DeliveryPartnerResponse getMyProfile() {
        DeliveryPartner partner = getCurrentDeliveryPartner();
        return mapToPartnerResponse(partner);
    }

    @Override
    @Transactional
    public DeliveryPartnerResponse updateProfile(DeliveryPartnerUpdateRequest request) {
        DeliveryPartner partner = getCurrentDeliveryPartner();
        partner.setVehicleType(request.getVehicleType());
        partner.setVehicleNumber(request.getVehicleNumber());
        DeliveryPartner saved = deliveryPartnerRepository.save(partner);
        return mapToPartnerResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryPartnerResponse toggleAvailability(boolean available) {
        DeliveryPartner partner = getCurrentDeliveryPartner();
        partner.setAvailable(available);
        DeliveryPartner saved = deliveryPartnerRepository.save(partner);
        return mapToPartnerResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryAssignmentResponse> getAvailableOrders() {
        List<Order> availableOrders = orderRepository.findAvailableForDelivery();
        return availableOrders.stream()
                .map(this::mapOrderToAvailableAssignmentResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeliveryAssignmentResponse claimOrder(Long orderId) {
        DeliveryPartner partner = getCurrentDeliveryPartner();
        partner = deliveryPartnerRepository.findByIdForUpdate(partner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner profile not found"));

        if (!partner.isActive()) {
            throw new BadRequestException("Your account is currently inactive. Contact support.");
        }
        if (!partner.isAvailable()) {
            throw new BadRequestException("You must be marked as available to accept orders.");
        }

        // Check if partner already has an active delivery
        Optional<DeliveryAssignment> activeOpt = deliveryAssignmentRepository
                .findFirstByDeliveryPartnerIdAndStatusIn(partner.getId(), ACTIVE_STATUSES);
        if (activeOpt.isPresent()) {
            throw new BadRequestException("You already have an active delivery in progress. Complete it before claiming another.");
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        if (order.getOrderType() != OrderType.DELIVERY) {
            throw new BadRequestException("Only delivery orders can be claimed.");
        }
        if (order.getStatus() != OrderStatus.READY_FOR_PICKUP) {
            throw new BadRequestException("Order is not ready for pickup yet. Current status: " + order.getStatus());
        }

        // Check if already claimed
        Optional<DeliveryAssignment> existingOpt = deliveryAssignmentRepository
                .findFirstByOrderIdAndStatusNot(orderId, DeliveryAssignmentStatus.CANCELLED);
        if (existingOpt.isPresent()) {
            throw new BadRequestException("Order has already been claimed or assigned.");
        }

        DeliveryAssignment assignment = DeliveryAssignment.builder()
                .order(order)
                .deliveryPartner(partner)
                .status(DeliveryAssignmentStatus.ACCEPTED)
                .assignedAt(LocalDateTime.now())
                .acceptedAt(LocalDateTime.now())
                .build();

        DeliveryAssignment saved = deliveryAssignmentRepository.save(assignment);
        log.info("Order {} claimed by delivery partner {}", order.getOrderNumber(), partner.getId());

        notificationService.sendNotification(order.getUser(), "Delivery Partner Assigned",
                partner.getUser().getFirstName() + " has accepted your delivery.",
                com.dalchini.notification.entity.NotificationType.DELIVERY_ASSIGNED, "ORDER", order.getId());
        notificationService.pushCustomerOrderUpdate(order.getUser().getId(), order.getId(),
                order.getOrderNumber(), "READY_FOR_PICKUP", "Delivery partner assigned");

        return mapToAssignmentResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryAssignmentResponse markPickedUp(Long orderId) {
        DeliveryPartner partner = getCurrentDeliveryPartner();

        DeliveryAssignment assignment = deliveryAssignmentRepository
                .findFirstByOrderIdAndStatusNot(orderId, DeliveryAssignmentStatus.CANCELLED)
                .orElseThrow(() -> new ResourceNotFoundException("No active delivery assignment found for order: " + orderId));

        if (!assignment.getDeliveryPartner().getId().equals(partner.getId())) {
            throw new BadRequestException("You are not assigned to this delivery.");
        }

        if (assignment.getStatus() != DeliveryAssignmentStatus.ACCEPTED && assignment.getStatus() != DeliveryAssignmentStatus.ASSIGNED) {
            throw new BadRequestException("Order cannot be marked picked up from state: " + assignment.getStatus());
        }

        assignment.setStatus(DeliveryAssignmentStatus.PICKED_UP);
        assignment.setPickedUpAt(LocalDateTime.now());
        DeliveryAssignment saved = deliveryAssignmentRepository.save(assignment);

        Order order = assignment.getOrder();
        OrderStatus previousStatus = order.getStatus();
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);

        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .previousStatus(previousStatus)
                .newStatus(OrderStatus.OUT_FOR_DELIVERY)
                .changedByRole("DELIVERY_PARTNER")
                .changedBy(partner.getUser())
                .notes("Picked up by " + partner.getUser().getFirstName())
                .build();
        order.getStatusHistory().add(history);
        orderRepository.save(order);

        notificationService.sendNotification(order.getUser(), "Out for Delivery",
                partner.getUser().getFirstName() + " has picked up your food and is on the way!",
                com.dalchini.notification.entity.NotificationType.ORDER_OUT_FOR_DELIVERY, "ORDER", order.getId());
        notificationService.pushCustomerOrderUpdate(order.getUser().getId(), order.getId(),
                order.getOrderNumber(), "OUT_FOR_DELIVERY", "Out for delivery");
        notificationService.broadcastKitchenOrderUpdate(order.getId(), order.getOrderNumber(),
                "OUT_FOR_DELIVERY", "Order picked up by " + partner.getUser().getFirstName());

        return mapToAssignmentResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryAssignmentResponse markDelivered(Long orderId, String notes) {
        DeliveryPartner partner = getCurrentDeliveryPartner();

        DeliveryAssignment assignment = deliveryAssignmentRepository
                .findFirstByOrderIdAndStatusNot(orderId, DeliveryAssignmentStatus.CANCELLED)
                .orElseThrow(() -> new ResourceNotFoundException("No active delivery assignment found for order: " + orderId));

        if (!assignment.getDeliveryPartner().getId().equals(partner.getId())) {
            throw new BadRequestException("You are not assigned to this delivery.");
        }

        if (assignment.getStatus() != DeliveryAssignmentStatus.PICKED_UP) {
            throw new BadRequestException("Order must be picked up before it can be marked as delivered.");
        }

        LocalDateTime now = LocalDateTime.now();
        String sanitizedNotes = com.dalchini.common.util.SanitizationUtil.sanitizeText(notes);
        assignment.setStatus(DeliveryAssignmentStatus.DELIVERED);
        assignment.setDeliveredAt(now);
        assignment.setNotes(sanitizedNotes);
        DeliveryAssignment saved = deliveryAssignmentRepository.save(assignment);

        Order order = assignment.getOrder();
        OrderStatus previousStatus = order.getStatus();
        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveredAt(now);

        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .previousStatus(previousStatus)
                .newStatus(OrderStatus.DELIVERED)
                .changedByRole("DELIVERY_PARTNER")
                .changedBy(partner.getUser())
                .notes(sanitizedNotes != null ? sanitizedNotes : "Order successfully delivered")
                .build();
        order.getStatusHistory().add(history);
        orderRepository.save(order);

        log.info("Order {} delivered successfully by partner {}", order.getOrderNumber(), partner.getId());

        notificationService.sendNotification(order.getUser(), "Delivered",
                "Your order " + order.getOrderNumber() + " has been delivered! Enjoy your meal.",
                com.dalchini.notification.entity.NotificationType.ORDER_DELIVERED, "ORDER", order.getId());
        notificationService.pushCustomerOrderUpdate(order.getUser().getId(), order.getId(),
                order.getOrderNumber(), "DELIVERED", "Order delivered");
        notificationService.broadcastKitchenOrderUpdate(order.getId(), order.getOrderNumber(),
                "DELIVERED", "Order delivered by " + partner.getUser().getFirstName());

        return mapToAssignmentResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryAssignmentResponse getActiveDelivery() {
        DeliveryPartner partner = getCurrentDeliveryPartner();
        Optional<DeliveryAssignment> activeOpt = deliveryAssignmentRepository
                .findFirstByDeliveryPartnerIdAndStatusIn(partner.getId(), ACTIVE_STATUSES);

        return activeOpt.map(this::mapToAssignmentResponse).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryAssignmentResponse> getDeliveryHistory() {
        DeliveryPartner partner = getCurrentDeliveryPartner();
        List<DeliveryAssignment> history = deliveryAssignmentRepository
                .findByDeliveryPartnerIdOrderByCreatedAtDesc(partner.getId());

        return history.stream().map(this::mapToAssignmentResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryStatsResponse getDeliveryStats() {
        DeliveryPartner partner = getCurrentDeliveryPartner();
        Long partnerId = partner.getId();

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);

        long totalCompleted = deliveryAssignmentRepository.countByDeliveryPartnerIdAndStatus(
                partnerId, DeliveryAssignmentStatus.DELIVERED);

        long todayCompleted = deliveryAssignmentRepository.countByDeliveryPartnerIdAndStatusAndDeliveredAtBetween(
                partnerId, DeliveryAssignmentStatus.DELIVERED, startOfDay, endOfDay);

        List<DeliveryAssignment> allCompleted = deliveryAssignmentRepository
                .findByDeliveryPartnerIdAndStatus(partnerId, DeliveryAssignmentStatus.DELIVERED);

        BigDecimal totalEarnings = allCompleted.stream()
                .map(da -> da.getOrder().getDeliveryFee())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal todayEarnings = allCompleted.stream()
                .filter(da -> da.getDeliveredAt() != null && !da.getDeliveredAt().isBefore(startOfDay) && !da.getDeliveredAt().isAfter(endOfDay))
                .map(da -> da.getOrder().getDeliveryFee())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean hasActive = deliveryAssignmentRepository
                .findFirstByDeliveryPartnerIdAndStatusIn(partnerId, ACTIVE_STATUSES).isPresent();

        return DeliveryStatsResponse.builder()
                .totalCompleted(totalCompleted)
                .todayCompleted(todayCompleted)
                .todayEarnings(todayEarnings)
                .totalEarnings(totalEarnings)
                .activeDeliveryInProgress(hasActive)
                .build();
    }

    @Override
    @Transactional
    public DeliveryAssignmentResponse assignOrderToPartner(Long orderId, Long partnerId) {
        DeliveryPartner partner = deliveryPartnerRepository.findByIdForUpdate(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner not found with id: " + partnerId));

        if (!partner.isActive() || !partner.isAvailable()) {
            throw new BadRequestException("Delivery partner is not active or available");
        }
        if (deliveryAssignmentRepository.findFirstByDeliveryPartnerIdAndStatusIn(partner.getId(), ACTIVE_STATUSES).isPresent()) {
            throw new BadRequestException("Delivery partner already has an active delivery in progress");
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        if (order.getOrderType() != OrderType.DELIVERY) {
            throw new BadRequestException("Only DELIVERY orders can be assigned to a delivery partner");
        }
        if (order.getStatus() != OrderStatus.READY_FOR_PICKUP) {
            throw new BadRequestException("Order must be READY_FOR_PICKUP before assignment. Current status: " + order.getStatus());
        }

        // Cancel existing non-delivered assignment if any
        Optional<DeliveryAssignment> existingOpt = deliveryAssignmentRepository
                .findFirstByOrderIdAndStatusNot(orderId, DeliveryAssignmentStatus.CANCELLED);
        existingOpt.ifPresent(existing -> {
            if (existing.getStatus() == DeliveryAssignmentStatus.DELIVERED) {
                throw new BadRequestException("Cannot reassign a delivered order");
            }
            existing.setStatus(DeliveryAssignmentStatus.CANCELLED);
            deliveryAssignmentRepository.save(existing);
        });

        DeliveryAssignment assignment = DeliveryAssignment.builder()
                .order(order)
                .deliveryPartner(partner)
                .status(DeliveryAssignmentStatus.ASSIGNED)
                .assignedAt(LocalDateTime.now())
                .build();

        DeliveryAssignment saved = deliveryAssignmentRepository.save(assignment);
        return mapToAssignmentResponse(saved);
    }

    private DeliveryPartner getCurrentDeliveryPartner() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof SecurityUser) {
            Long userId = ((SecurityUser) principal).getId();
            return deliveryPartnerRepository.findByUserId(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("No delivery partner profile associated with user id: " + userId));
        }
        throw new IllegalStateException("User not authenticated");
    }

    private DeliveryPartnerResponse mapToPartnerResponse(DeliveryPartner partner) {
        User user = partner.getUser();
        Long partnerId = partner.getId();

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);

        long totalCompleted = deliveryAssignmentRepository.countByDeliveryPartnerIdAndStatus(
                partnerId, DeliveryAssignmentStatus.DELIVERED);
        long todayCompleted = deliveryAssignmentRepository.countByDeliveryPartnerIdAndStatusAndDeliveredAtBetween(
                partnerId, DeliveryAssignmentStatus.DELIVERED, startOfDay, endOfDay);
        boolean hasActive = deliveryAssignmentRepository
                .findFirstByDeliveryPartnerIdAndStatusIn(partnerId, ACTIVE_STATUSES).isPresent();

        return DeliveryPartnerResponse.builder()
                .id(partner.getId())
                .userId(user.getId())
                .name(user.getFirstName() + " " + user.getLastName())
                .phone(user.getPhone())
                .vehicleType(partner.getVehicleType())
                .vehicleNumber(partner.getVehicleNumber())
                .available(partner.isAvailable())
                .active(partner.isActive())
                .totalCompletedDeliveries(totalCompleted)
                .todayCompletedDeliveries(todayCompleted)
                .hasActiveDelivery(hasActive)
                .build();
    }

    private DeliveryAssignmentResponse mapToAssignmentResponse(DeliveryAssignment da) {
        Order order = da.getOrder();
        User customer = order.getUser();
        User partnerUser = da.getDeliveryPartner().getUser();

        return DeliveryAssignmentResponse.builder()
                .id(da.getId())
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .assignmentStatus(da.getStatus())
                .orderStatus(order.getStatus())
                .assignedAt(da.getAssignedAt())
                .acceptedAt(da.getAcceptedAt())
                .pickedUpAt(da.getPickedUpAt())
                .deliveredAt(da.getDeliveredAt())
                .notes(da.getNotes())
                .totalAmount(order.getTotalAmount())
                .deliveryFee(order.getDeliveryFee())
                .deliveryAddressSnapshot(order.getDeliveryAddressSnapshot())
                .customerName(customer.getFirstName() + " " + customer.getLastName())
                .customerPhone(customer.getPhone())
                .restaurantName(order.getRestaurant().getName())
                .restaurantAddress(order.getRestaurant().getAddressLine())
                .restaurantPhone(order.getRestaurant().getPhone())
                .deliveryPartnerId(da.getDeliveryPartner().getId())
                .deliveryPartnerName(partnerUser.getFirstName() + " " + partnerUser.getLastName())
                .build();
    }

    private DeliveryAssignmentResponse mapOrderToAvailableAssignmentResponse(Order order) {
        User customer = order.getUser();
        return DeliveryAssignmentResponse.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .assignmentStatus(null)
                .orderStatus(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .deliveryFee(order.getDeliveryFee())
                .deliveryAddressSnapshot(order.getDeliveryAddressSnapshot())
                .customerName(customer.getFirstName() + " " + customer.getLastName())
                .customerPhone(customer.getPhone())
                .restaurantName(order.getRestaurant().getName())
                .restaurantAddress(order.getRestaurant().getAddressLine())
                .restaurantPhone(order.getRestaurant().getPhone())
                .build();
    }
}
