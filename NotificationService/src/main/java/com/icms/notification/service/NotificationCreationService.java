package com.icms.notification.service;

import com.icms.notification.entity.Notification;
import com.icms.notification.enums.NotificationType;

public interface NotificationCreationService {

    Notification createNotification(
            String eventId,
            NotificationType type,
            Long customerId,
            String customerNumber,
            String recipientEmail,
            String subject,
            String message
    );
}