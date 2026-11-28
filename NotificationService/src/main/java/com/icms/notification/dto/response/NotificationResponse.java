package com.icms.notification.dto.response;

import com.icms.notification.enums.NotificationStatus;
import com.icms.notification.enums.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(

        Long id,

        String eventId,

        NotificationType type,

        Long customerId,

        String customerNumber,

        String recipientEmail,

        String subject,

        String message,

        NotificationStatus status,

        LocalDateTime createdAt,

        LocalDateTime sentAt
) {
}