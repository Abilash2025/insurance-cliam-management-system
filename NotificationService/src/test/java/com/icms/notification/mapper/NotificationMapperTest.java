package com.icms.notification.mapper;

import com.icms.notification.entity.Notification;
import com.icms.notification.enums.NotificationStatus;
import com.icms.notification.enums.NotificationType;
import com.icms.notification.dto.response.NotificationResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class NotificationMapperTest {

    private final NotificationMapper mapper = new NotificationMapper();

    @Test
    void shouldMapNotificationToResponse() {

        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime sentAt = createdAt.plusMinutes(1);

        Notification notification = new Notification();

        notification.setId(1L);
        notification.setEventId("event-123");
        notification.setType(NotificationType.CLAIM_APPROVED);
        notification.setCustomerId(10L);
        notification.setCustomerNumber("CUS-000010");
        notification.setRecipientEmail("john@example.com");
        notification.setSubject("Claim approved");
        notification.setMessage("Your claim has been approved.");
        notification.setStatus(NotificationStatus.SENT);
        notification.setCreatedAt(createdAt);
        notification.setSentAt(sentAt);

        NotificationResponse response =
                mapper.toResponse(notification);

        assertEquals(1L, response.id());
        assertEquals("event-123", response.eventId());
        assertEquals(
                NotificationType.CLAIM_APPROVED,
                response.type()
        );
        assertEquals(10L, response.customerId());
        assertEquals(
                "CUS-000010",
                response.customerNumber()
        );
        assertEquals(
                "john@example.com",
                response.recipientEmail()
        );
        assertEquals(
                "Claim approved",
                response.subject()
        );
        assertEquals(
                "Your claim has been approved.",
                response.message()
        );
        assertEquals(
                NotificationStatus.SENT,
                response.status()
        );
        assertEquals(createdAt, response.createdAt());
        assertEquals(sentAt, response.sentAt());
    }
}