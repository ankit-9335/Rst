package com.dalchini.payment.service;

import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.order.entity.Order;
import com.dalchini.order.entity.OrderStatus;
import com.dalchini.order.entity.OrderStatusHistory;
import com.dalchini.order.repository.OrderRepository;
import com.dalchini.payment.dto.InitiatePaymentRequest;
import com.dalchini.payment.dto.PaymentResponse;
import com.dalchini.payment.dto.RefundResponse;
import com.dalchini.payment.dto.VerifyPaymentRequest;
import com.dalchini.payment.entity.Payment;
import com.dalchini.payment.entity.PaymentStatus;
import com.dalchini.payment.entity.ProcessedWebhookEvent;
import com.dalchini.payment.entity.Refund;
import com.dalchini.payment.entity.RefundStatus;
import com.dalchini.payment.gateway.PaymentGateway;
import com.dalchini.payment.repository.PaymentRepository;
import com.dalchini.payment.repository.ProcessedWebhookEventRepository;
import com.dalchini.payment.repository.RefundRepository;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final RefundRepository refundRepository;
    private final ProcessedWebhookEventRepository processedWebhookEventRepository;
    private final UserRepository userRepository;
    private final PaymentGateway paymentGateway;
    private final ObjectMapper objectMapper;
    private final com.dalchini.notification.service.NotificationService notificationService;
    private final PaymentFailureAuditService paymentFailureAuditService;
    private final Environment environment;

    @Value("${app.razorpay.key-id:}")
    private String razorpayKeyId;
    private final com.dalchini.security.RateLimitingService rateLimitingService;

    @Override
    @Transactional
    public PaymentResponse initiatePayment(InitiatePaymentRequest request) {
        if (!rateLimitingService.tryConsumePayment(String.valueOf(request.getOrderId()))) {
            throw new BadRequestException("Too many payment attempts for this order. Please try again in a few minutes.");
        }

        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + request.getOrderId()));

        validateOrderAccess(order);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot pay for a cancelled order");
        }

        Optional<Payment> existingPaymentOpt = paymentRepository.findByOrderId(order.getId());
        if (existingPaymentOpt.isPresent()) {
            Payment existingPayment = existingPaymentOpt.get();
            if (existingPayment.getStatus() == PaymentStatus.CAPTURED) {
                throw new BadRequestException("Order is already paid");
            }
            if (existingPayment.getStatus() == PaymentStatus.REFUNDED) {
                throw new BadRequestException("Order payment has already been refunded");
            }
            if (existingPayment.getStatus() == PaymentStatus.CREATED && existingPayment.getRazorpayOrderId() != null) {
                return mapToPaymentResponse(existingPayment);
            }
        }

        Map<String, Object> gatewayOrder = paymentGateway.createOrder(
                order.getTotalAmount(),
                "INR",
                order.getOrderNumber()
        );

        String razorpayOrderId = (String) gatewayOrder.get("id");
        String gatewayResponseJson = serializeJson(gatewayOrder);

        Payment payment = existingPaymentOpt.orElseGet(() -> Payment.builder()
                .order(order)
                .amount(order.getTotalAmount())
                .currency("INR")
                .build());

        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setStatus(PaymentStatus.CREATED);
        payment.setGatewayResponse(gatewayResponseJson);

        Payment savedPayment = paymentRepository.save(payment);
        return mapToPaymentResponse(savedPayment);
    }

    @Override
    @Transactional
    public PaymentResponse verifyPayment(VerifyPaymentRequest request) {
        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + request.getOrderId()));

        validateOrderAccess(order);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot verify payment for a cancelled order");
        }

        Payment payment = paymentRepository.findByOrderId(order.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No payment record found for order: " + order.getId()));

        if (payment.getStatus() == PaymentStatus.CAPTURED) {
            return mapToPaymentResponse(payment);
        }
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new BadRequestException("Payment has already been refunded");
        }

        if (payment.getRazorpayOrderId() == null || !payment.getRazorpayOrderId().equals(request.getRazorpayOrderId())) {
            throw new BadRequestException("Razorpay order ID does not match the initiated payment");
        }

        if (environment != null && environment.acceptsProfiles(Profiles.of("prod"))) {
            if (request.getRazorpayOrderId().startsWith("order_mock_")
                    || request.getRazorpayPaymentId().startsWith("pay_mock_")
                    || request.getRazorpayPaymentId().startsWith("pay_demo_")
                    || "mock_signature".equalsIgnoreCase(request.getRazorpaySignature())) {
                throw new BadRequestException("Mock payments are not permitted in production");
            }
        }

        boolean isValidSignature = paymentGateway.verifySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
        );

        if (!isValidSignature) {
            paymentFailureAuditService.recordFailedSignature(payment.getId(), "Signature verification failed");
            throw new BadRequestException("Invalid payment signature");
        }

        Map<String, Object> paymentDetails = paymentGateway.fetchPaymentDetails(request.getRazorpayPaymentId());
        if (paymentDetails == null || paymentDetails.isEmpty()) {
            throw new BadRequestException("Could not verify payment details from gateway");
        }
        Object gatewayStatusObj = paymentDetails.get("status");
        if (gatewayStatusObj == null || !"captured".equalsIgnoreCase(gatewayStatusObj.toString())) {
            throw new BadRequestException("Payment is not captured on gateway. Status: " + gatewayStatusObj);
        }
        Object gatewayOrderIdObj = paymentDetails.get("order_id");
        if (gatewayOrderIdObj == null || !payment.getRazorpayOrderId().equals(gatewayOrderIdObj.toString())) {
            throw new BadRequestException("Gateway payment order_id mismatch");
        }
        Object gatewayAmountObj = paymentDetails.get("amount");
        if (!(gatewayAmountObj instanceof Number amountNum)) {
            throw new BadRequestException("Gateway payment amount is missing");
        }
        long expectedPaise = com.dalchini.common.util.MoneyUtil.toPaise(payment.getAmount());
        if (amountNum.longValue() != expectedPaise) {
            throw new BadRequestException("Gateway payment amount mismatch");
        }
        Object gatewayCurrencyObj = paymentDetails.get("currency");
        String expectedCurrency = payment.getCurrency() != null ? payment.getCurrency() : "INR";
        if (gatewayCurrencyObj == null || !expectedCurrency.equalsIgnoreCase(gatewayCurrencyObj.toString())) {
            throw new BadRequestException("Gateway payment currency mismatch");
        }
        String method = (String) paymentDetails.getOrDefault("method", "razorpay");

        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setRazorpaySignature(request.getRazorpaySignature());
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setMethod(method);
        payment.setPaidAt(LocalDateTime.now());
        payment.setGatewayResponse(serializeJson(paymentDetails));

        Payment savedPayment = paymentRepository.save(payment);

        if (order.getStatus() == OrderStatus.PENDING) {
            order.setStatus(OrderStatus.CONFIRMED);
            order.setConfirmedAt(LocalDateTime.now());

            OrderStatusHistory history = OrderStatusHistory.builder()
                    .order(order)
                    .previousStatus(OrderStatus.PENDING)
                    .newStatus(OrderStatus.CONFIRMED)
                    .changedByRole("SYSTEM")
                    .notes("Payment captured successfully (Payment ID: " + request.getRazorpayPaymentId() + ")")
                    .build();
            order.getStatusHistory().add(history);
            orderRepository.save(order);
        }

        notificationService.sendNotification(order.getUser(), "Payment Received",
                "Your payment of ₹" + savedPayment.getAmount() + " for order " + order.getOrderNumber() + " was successful.",
                com.dalchini.notification.entity.NotificationType.PAYMENT_SUCCESS, "ORDER", order.getId());
        notificationService.pushCustomerOrderUpdate(order.getUser().getId(), order.getId(),
                order.getOrderNumber(), "CONFIRMED", "Payment successful");
        notificationService.broadcastKitchenOrderUpdate(order.getId(), order.getOrderNumber(),
                "CONFIRMED", "Payment received for order " + order.getOrderNumber());

        return mapToPaymentResponse(savedPayment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        validateOrderAccess(order);

        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment found for order: " + orderId));

        return mapToPaymentResponse(payment);
    }

    @Override
    @Transactional
    public RefundResponse refundPayment(Long orderId, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment found for order: " + orderId));

        if (payment.getStatus() != PaymentStatus.CAPTURED) {
            throw new BadRequestException("Only captured payments can be refunded. Current payment status: " + payment.getStatus());
        }

        Optional<Refund> existingRefund = refundRepository.findByOrderId(orderId);
        if (existingRefund.isPresent()) {
            RefundStatus existingStatus = existingRefund.get().getStatus();
            if (existingStatus == RefundStatus.PROCESSED) {
                throw new BadRequestException("Order has already been refunded");
            }
            if (existingStatus == RefundStatus.INITIATED) {
                throw new BadRequestException("A refund is already in progress for this order");
            }
        }

        String sanitizedReason = com.dalchini.common.util.SanitizationUtil.sanitizeText(reason);
        Map<String, Object> gatewayRefund = paymentGateway.initiateRefund(
                payment.getRazorpayPaymentId(),
                payment.getAmount(),
                sanitizedReason != null ? sanitizedReason : "Order cancelled"
        );

        Object refundStatusObj = gatewayRefund.get("status");
        String gatewayRefundStatus = refundStatusObj != null ? refundStatusObj.toString() : "pending";
        if ("failed".equalsIgnoreCase(gatewayRefundStatus)) {
            throw new com.dalchini.common.exception.PaymentException("Payment gateway rejected refund request");
        }

        boolean isProcessed = "processed".equalsIgnoreCase(gatewayRefundStatus);
        String razorpayRefundId = (String) gatewayRefund.get("id");
        Long currentUserId = getCurrentUserId();
        User currentUser = userRepository.findById(currentUserId).orElse(null);

        Refund refund = existingRefund.orElseGet(() -> Refund.builder()
                .order(order)
                .payment(payment)
                .amount(payment.getAmount())
                .initiatedBy(currentUser)
                .build());

        refund.setRazorpayRefundId(razorpayRefundId);
        refund.setStatus(isProcessed ? RefundStatus.PROCESSED : RefundStatus.INITIATED);
        refund.setReason(sanitizedReason);
        refund.setInitiatedAt(LocalDateTime.now());
        refund.setProcessedAt(isProcessed ? LocalDateTime.now() : null);
        refund.setGatewayResponse(serializeJson(gatewayRefund));

        Refund savedRefund = refundRepository.save(refund);

        if (isProcessed) {
            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
            notificationService.sendNotification(order.getUser(), "Refund Processed",
                    "A refund of ₹" + savedRefund.getAmount() + " has been processed for order " + order.getOrderNumber(),
                    com.dalchini.notification.entity.NotificationType.REFUND_PROCESSED, "ORDER", order.getId());
        }

        return RefundResponse.builder()
                .id(savedRefund.getId())
                .orderId(order.getId())
                .razorpayRefundId(savedRefund.getRazorpayRefundId())
                .amount(savedRefund.getAmount())
                .status(savedRefund.getStatus())
                .reason(savedRefund.getReason())
                .initiatedAt(savedRefund.getInitiatedAt())
                .processedAt(savedRefund.getProcessedAt())
                .build();
    }

    @Override
    @Transactional
    public void processWebhook(String payload, String signatureHeader) {
        processWebhook(payload, signatureHeader, null);
    }

    @Override
    @Transactional
    public void processWebhook(String payload, String signatureHeader, String eventIdHeader) {
        if (!paymentGateway.verifyWebhookSignature(payload, signatureHeader)) {
            log.warn("Rejected webhook with invalid or missing signature");
            throw new BadRequestException("Invalid webhook signature");
        }

        try {
            JsonNode rootNode = objectMapper.readTree(payload);
            String eventType = rootNode.path("event").asText("");
            String eventId = (eventIdHeader != null && !eventIdHeader.isBlank())
                    ? eventIdHeader.trim()
                    : (rootNode.has("event_id") ? rootNode.path("event_id").asText()
                        : (rootNode.has("id") ? rootNode.path("id").asText() : computeDeterministicEventId(eventType, payload)));

            // Idempotency check
            if (processedWebhookEventRepository.existsByEventId(eventId)) {
                log.info("Webhook event {} already processed, skipping.", eventId);
                return;
            }

            log.info("Processing webhook event: {} with id: {}", eventType, eventId);

            if ("payment.captured".equalsIgnoreCase(eventType)) {
                JsonNode paymentEntity = rootNode.path("payload").path("payment").path("entity");
                String razorpayOrderId = paymentEntity.path("order_id").asText();
                String razorpayPaymentId = paymentEntity.path("id").asText();
                String method = paymentEntity.path("method").asText("razorpay");

                Optional<Payment> paymentOpt = paymentRepository.findByRazorpayOrderId(razorpayOrderId);
                if (paymentOpt.isPresent()) {
                    Payment payment = paymentOpt.get();
                    if (paymentEntity.has("amount")) {
                        long paidPaise = paymentEntity.path("amount").asLong(-1L);
                        long expectedPaise = com.dalchini.common.util.MoneyUtil.toPaise(payment.getAmount());
                        if (paidPaise != expectedPaise) {
                            throw new BadRequestException("Webhook payment amount mismatch");
                        }
                    }
                    if (payment.getStatus() != PaymentStatus.CAPTURED) {
                        payment.setStatus(PaymentStatus.CAPTURED);
                        payment.setRazorpayPaymentId(razorpayPaymentId);
                        payment.setMethod(method);
                        payment.setPaidAt(LocalDateTime.now());
                        paymentRepository.save(payment);

                        Order order = payment.getOrder();
                        if (order != null && order.getStatus() == OrderStatus.PENDING) {
                            order.setStatus(OrderStatus.CONFIRMED);
                            order.setConfirmedAt(LocalDateTime.now());
                            OrderStatusHistory history = OrderStatusHistory.builder()
                                    .order(order)
                                    .previousStatus(OrderStatus.PENDING)
                                    .newStatus(OrderStatus.CONFIRMED)
                                    .changedByRole("WEBHOOK")
                                    .notes("Payment captured via webhook (Payment ID: " + razorpayPaymentId + ")")
                                    .build();
                            order.getStatusHistory().add(history);
                            orderRepository.save(order);
                        }
                    }
                }
            } else if ("payment.failed".equalsIgnoreCase(eventType)) {
                JsonNode paymentEntity = rootNode.path("payload").path("payment").path("entity");
                String razorpayOrderId = paymentEntity.path("order_id").asText();
                String errorDescription = paymentEntity.path("error_description").asText("Payment failed");

                Optional<Payment> paymentOpt = paymentRepository.findByRazorpayOrderId(razorpayOrderId);
                if (paymentOpt.isPresent()) {
                    Payment payment = paymentOpt.get();
                    if (payment.getStatus() == PaymentStatus.CREATED) {
                        payment.setStatus(PaymentStatus.FAILED);
                        payment.setFailureReason(errorDescription);
                        paymentRepository.save(payment);
                    }
                }
            } else if ("refund.processed".equalsIgnoreCase(eventType)) {
                JsonNode refundEntity = rootNode.path("payload").path("refund").path("entity");
                String razorpayRefundId = refundEntity.path("id").asText();
                refundRepository.findByRazorpayRefundId(razorpayRefundId).ifPresent(refund -> {
                    if (refund.getStatus() != RefundStatus.PROCESSED) {
                        refund.setStatus(RefundStatus.PROCESSED);
                        refund.setProcessedAt(LocalDateTime.now());
                        refundRepository.save(refund);

                        Payment payment = refund.getPayment();
                        if (payment != null && payment.getStatus() != PaymentStatus.REFUNDED) {
                            payment.setStatus(PaymentStatus.REFUNDED);
                            paymentRepository.save(payment);
                        }
                    }
                });
            } else if ("refund.failed".equalsIgnoreCase(eventType)) {
                JsonNode refundEntity = rootNode.path("payload").path("refund").path("entity");
                String razorpayRefundId = refundEntity.path("id").asText();
                refundRepository.findByRazorpayRefundId(razorpayRefundId).ifPresent(refund -> {
                    if (refund.getStatus() == RefundStatus.INITIATED) {
                        refund.setStatus(RefundStatus.FAILED);
                        refundRepository.save(refund);
                    }
                });
            }

            ProcessedWebhookEvent event = ProcessedWebhookEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .payload(payload)
                    .processedAt(LocalDateTime.now())
                    .build();
            try {
                processedWebhookEventRepository.save(event);
            } catch (DataIntegrityViolationException dup) {
                log.info("Webhook event {} already recorded concurrently, skipping.", eventId);
            }

        } catch (Exception e) {
            log.error("Failed to process payment webhook: {}", e.getMessage(), e);
            throw new BadRequestException("Webhook processing error: " + e.getMessage());
        }
    }

    private void validateOrderAccess(Order order) {
        Long currentUserId = getCurrentUserId();
        SecurityUser securityUser = getSecurityUser();
        boolean isOwnerOrAdmin = securityUser.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER") || a.getAuthority().equals("ROLE_ADMIN"));

        if (!order.getUser().getId().equals(currentUserId) && !isOwnerOrAdmin) {
            throw new ResourceNotFoundException("Order not found with id: " + order.getId());
        }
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

    private PaymentResponse mapToPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrder().getId())
                .orderNumber(payment.getOrder().getOrderNumber())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .razorpayKeyId(razorpayKeyId)
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .method(payment.getMethod())
                .failureReason(payment.getFailureReason())
                .paidAt(payment.getPaidAt())
                .createdAt(payment.getCreatedAt())
                .build();
    }

    private String computeDeterministicEventId(String eventType, String payload) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((eventType + ":" + payload).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return "evt_" + java.util.HexFormat.of().formatHex(hash).substring(0, 24);
        } catch (Exception e) {
            return "evt_" + Integer.toHexString((eventType + ":" + payload).hashCode());
        }
    }

    private String serializeJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (Exception e) {
            log.warn("Could not serialize object to JSON: {}", e.getMessage());
            return "{}";
        }
    }
}
