package com.dalchini.notification.service;

import com.dalchini.notification.dto.LiveOrderUpdateMessage;
import com.dalchini.notification.dto.NotificationResponse;
import com.dalchini.notification.dto.UnreadCountResponse;
import com.dalchini.notification.entity.NotificationType;
import com.dalchini.user.entity.User;

import java.util.List;

public interface NotificationService {
    void sendNotification(User recipient, String title, String message, NotificationType type, String refType, Long refId);
    void broadcastKitchenOrderUpdate(Long orderId, String orderNumber, String status, String message);
    void broadcastDeliveryQueueUpdate(Long orderId, String orderNumber, String status, String message);
    void pushCustomerOrderUpdate(Long userId, Long orderId, String orderNumber, String status, String message);

    List<NotificationResponse> getMyNotifications(boolean unreadOnly);
    UnreadCountResponse getUnreadCount();
    void markAsRead(Long notificationId);
    void markAllAsRead();
}
