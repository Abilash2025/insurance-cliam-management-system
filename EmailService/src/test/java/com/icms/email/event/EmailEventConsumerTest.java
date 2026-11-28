package com.icms.email.event;

import com.icms.email.service.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailEventConsumerTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private EmailEventConsumer consumer;

    @Test
    void shouldSendEmailWhenNotificationEmailEventIsReceived() {

        NotificationEmailEvent event =
                createEvent();

        consumer.handleNotificationEmail(event);

        verify(emailService)
                .sendEmail(
                        "john@example.com",
                        "Claim approved",
                        "Your claim has been approved."
                );

        verifyNoMoreInteractions(emailService);
    }

    @Test
    void shouldPassCorrectEmailDetailsToEmailService() {

        NotificationEmailEvent event =
                createEvent();

        event.setRecipientEmail(
                "customer@example.com"
        );

        event.setSubject(
                "Policy activated"
        );

        event.setMessage(
                "Your insurance policy has been activated."
        );

        consumer.handleNotificationEmail(event);

        verify(emailService)
                .sendEmail(
                        "customer@example.com",
                        "Policy activated",
                        "Your insurance policy has been activated."
                );
    }

    @Test
    void shouldPropagateExceptionWhenEmailSendingFails() {

        NotificationEmailEvent event =
                createEvent();

        doThrow(
                new RuntimeException(
                        "SMTP server unavailable"
                )
        )
        .when(emailService)
        .sendEmail(
                anyString(),
                anyString(),
                anyString()
        );

        RuntimeException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        RuntimeException.class,
                        () -> consumer.handleNotificationEmail(event)
                );

        org.junit.jupiter.api.Assertions.assertEquals(
                "SMTP server unavailable",
                exception.getMessage()
        );

        verify(emailService)
                .sendEmail(
                        "john@example.com",
                        "Claim approved",
                        "Your claim has been approved."
                );
    }

    private NotificationEmailEvent createEvent() {

        NotificationEmailEvent event =
                new NotificationEmailEvent();

        event.setEventId(
                "notification-email-event-123"
        );

        event.setEventType(
                "NOTIFICATION_EMAIL"
        );

        event.setSource(
                "notification-service"
        );

        event.setTimestamp(
                LocalDateTime.now()
        );

        event.setCorrelationId(
                "correlation-123"
        );

        event.setNotificationId(100L);

        event.setCustomerId(10L);

        event.setCustomerNumber(
                "CUS-000010"
        );

        event.setRecipientEmail(
                "john@example.com"
        );

        event.setSubject(
                "Claim approved"
        );

        event.setMessage(
                "Your claim has been approved."
        );

        return event;
    }
}