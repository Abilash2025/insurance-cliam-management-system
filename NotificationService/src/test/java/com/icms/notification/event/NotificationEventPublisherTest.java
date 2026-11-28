package com.icms.notification.event;

import com.icms.notification.entity.Notification;
import com.icms.notification.enums.NotificationStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private NotificationEventPublisher eventPublisher;

    @Test
    void shouldPublishNotificationEmailEvent() {

        Notification notification =
                new Notification();

        notification.setId(1L);
        notification.setEventId("claim-event-123");
        notification.setCustomerId(10L);
        notification.setCustomerNumber(
                "CUS-000010"
        );
        notification.setRecipientEmail(
                "john@example.com"
        );
        notification.setSubject(
                "Claim approved"
        );
        notification.setMessage(
                "Your claim has been approved."
        );
        notification.setStatus(
                NotificationStatus.PENDING
        );

        eventPublisher.publishEmailNotification(notification);

        ArgumentCaptor<NotificationEmailEvent>
                eventCaptor =
                ArgumentCaptor.forClass(
                        NotificationEmailEvent.class
                );

        verify(rabbitTemplate)
                .convertAndSend(
                        eq("notification.exchange"),
                        eq("notification.email"),
                        eventCaptor.capture(),
                        any(CorrelationData.class)
                );

        NotificationEmailEvent event =
                eventCaptor.getValue();

        assertNotNull(event.getEventId());
        assertEquals(
                "NOTIFICATION_EMAIL",
                event.getEventType()
        );
        assertEquals(
                "notification-service",
                event.getSource()
        );

        assertEquals(
                1L,
                event.getNotificationId()
        );

        assertEquals(
                10L,
                event.getCustomerId()
        );

        assertEquals(
                "CUS-000010",
                event.getCustomerNumber()
        );

        assertEquals(
                "john@example.com",
                event.getRecipientEmail()
        );

        assertEquals(
                "Claim approved",
                event.getSubject()
        );

        assertEquals(
                "Your claim has been approved.",
                event.getMessage()
        );

        verifyNoMoreInteractions(
                rabbitTemplate
        );
    }
}