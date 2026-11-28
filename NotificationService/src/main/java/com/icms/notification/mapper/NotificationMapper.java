package com.icms.notification.mapper;

import com.icms.notification.dto.response.NotificationResponse;
import com.icms.notification.entity.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                notification.getEventId(),
                notification.getType(),
                notification.getCustomerId(),
                notification.getCustomerNumber(),
                notification.getRecipientEmail(),
                notification.getSubject(),
                notification.getMessage(),
                notification.getStatus(),
                notification.getCreatedAt(),
                notification.getSentAt()
        );
    }
}