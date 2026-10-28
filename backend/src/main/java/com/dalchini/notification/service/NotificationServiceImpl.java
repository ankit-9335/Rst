package com.dalchini.notification.service;

import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.notification.dto.LiveOrderUpdateMessage;
import com.dalchini.notification.dto.NotificationResponse;
import com.dalchini.notification.dto.UnreadCountResponse;
import com.dalchini.notification.entity.Notification;
import com.dalchini.notification.entity.NotificationType;
import com.dalchini.notification.repository.NotificationRepository;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional
    public void sendNotification(User recipient, String title, String message, NotificationType type, String refType, Long refId) {
        if (recipient == null) {
            log.warn("Cannot send notification: recipient is null");
            return;
        }

        Notification notification = Notification.builder()
                .user(recipient)
                .title(title)
                .message(message)
                .type(type)
                .referenceType(refType)
                .referenceId(refId)
                .isRead(false)
                .build();

        Notification saved = notificationRepository.save(notification);

        NotificationResponse response = mapToResponse(saved);

        // Push real-time to user's private notification channel
        try {
            messagingTemplate.convertAndSend("/topic/notifications/user-" + recipient.getId(), response);
        } catch (Exception e) {
            log.warn("Failed to push websocket notification to user {}: {}", recipient.getId(), e.getMessage());
        }
    }

    @Override
    public void broadcastKitchenOrderUpdate(Long orderId, String orderNumber, String status, String message) {
        LiveOrderUpdateMessage update = LiveOrderUpdateMessage.builder()
                .orderId(orderId)
                .orderNumber(orderNumber)
                .status(status)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();

        try {
            messagingTemplate.convertAndSend("/topic/kitchen-orders", update);
        } catch (Exception e) {
            log.warn("Failed to broadcast kitchen order update: {}", e.getMessage());
        }
    }

    @Override
    public void broadcastDeliveryQueueUpdate(Long orderId, String orderNumber, String status, String message) {
        LiveOrderUpdateMessage update = LiveOrderUpdateMessage.builder()
                .orderId(orderId)
                .orderNumber(orderNumber)
                .status(status)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();

        try {
            messagingTemplate.convertAndSend("/topic/delivery-queue", update);
        } catch (Exception e) {
            log.warn("Failed to broadcast delivery queue update: {}", e.getMessage());
        }
    }

    @Override
    public void pushCustomerOrderUpdate(Long userId, Long orderId, String orderNumber, String status, String message) {
        LiveOrderUpdateMessage update = LiveOrderUpdateMessage.builder()
                .orderId(orderId)
                .orderNumber(orderNumber)
                .status(status)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();

        try {
            messagingTemplate.convertAndSend("/topic/orders/order-" + orderId, update);
            if (userId != null) {
                messagingTemplate.convertAndSend("/topic/orders/user-" + userId, update);
            }
        } catch (Exception e) {
            log.warn("Failed to push customer order update for order {}: {}", orderId, e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(boolean unreadOnly) {
        Long userId = getCurrentUserId();
        List<Notification> list = unreadOnly
                ? notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponse getUnreadCount() {
        Long userId = getCurrentUserId();
        long count = notificationRepository.countByUserIdAndIsReadFalse(userId);
        return UnreadCountResponse.builder().unreadCount(count).build();
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId) {
        Long userId = getCurrentUserId();
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));

        if (!notification.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Notification not found with id: " + notificationId);
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
    }

    @Override
    @Transactional
    public void markAllAsRead() {
        Long userId = getCurrentUserId();
        notificationRepository.markAllAsReadByUserId(userId);
    }

    private Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof SecurityUser) {
            return ((SecurityUser) principal).getId();
        }
        throw new IllegalStateException("User not authenticated");
    }

    private NotificationResponse mapToResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType())
                .referenceType(n.getReferenceType())
                .referenceId(n.getReferenceId())
                .read(n.isRead())
                .readAt(n.getReadAt())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
