package com.icms.notification.service;

import com.icms.notification.entity.Notification;
import com.icms.notification.enums.NotificationStatus;
import com.icms.notification.enums.NotificationType;
import com.icms.notification.event.NotificationEventPublisher;
import com.icms.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationCreationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationEventPublisher eventPublisher;

    @InjectMocks
    private NotificationCreationServiceImpl service;

    @Test
    void shouldCreateNotificationSuccessfully() {

        String eventId = "event-123";

        when(notificationRepository.existsByEventId(eventId))
                .thenReturn(false);

        Notification savedNotification =
                new Notification();

        savedNotification.setEventId(eventId);
        savedNotification.setType(
                NotificationType.CUSTOMER_CREATED
        );
        savedNotification.setCustomerId(1L);
        savedNotification.setCustomerNumber(
                "CUS-000001"
        );
        savedNotification.setRecipientEmail(
                "john@example.com"
        );
        savedNotification.setSubject(
                "Welcome to ICMS"
        );
        savedNotification.setMessage(
                "Your account has been created."
        );
        savedNotification.setStatus(
                NotificationStatus.PENDING
        );

        when(notificationRepository.save(
                any(Notification.class)
        )).thenReturn(savedNotification);

        Notification result =
                service.createNotification(
                        eventId,
                        NotificationType.CUSTOMER_CREATED,
                        1L,
                        "CUS-000001",
                        "john@example.com",
                        "Welcome to ICMS",
                        "Your account has been created."
                );

        assertSame(
                savedNotification,
                result
        );

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(
                        Notification.class
                );

        verify(notificationRepository)
                .save(captor.capture());

        Notification notification =
                captor.getValue();

        assertEquals(
                eventId,
                notification.getEventId()
        );

        assertEquals(
                NotificationType.CUSTOMER_CREATED,
                notification.getType()
        );

        assertEquals(
                1L,
                notification.getCustomerId()
        );

        assertEquals(
                "CUS-000001",
                notification.getCustomerNumber()
        );

        assertEquals(
                "john@example.com",
                notification.getRecipientEmail()
        );

        assertEquals(
                NotificationStatus.PENDING,
                notification.getStatus()
        );

        verify(eventPublisher)
                .publishEmailNotification(
                        savedNotification
                );
    }

    @Test
    void shouldReturnExistingNotificationForDuplicateEvent() {

        String eventId = "event-123";

        Notification existing =
                new Notification();

        existing.setEventId(eventId);

        existing.setType(
                NotificationType.CUSTOMER_CREATED
        );

        when(notificationRepository.existsByEventId(eventId))
                .thenReturn(true);

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(
                        Optional.of(existing)
                );

        Notification result =
                service.createNotification(
                        eventId,
                        NotificationType.CUSTOMER_CREATED,
                        1L,
                        "CUS-000001",
                        "john@example.com",
                        "Welcome to ICMS",
                        "Your account has been created."
                );

        assertSame(
                existing,
                result
        );

        verify(notificationRepository)
                .existsByEventId(eventId);

        verify(notificationRepository)
                .findByEventId(eventId);

        verify(notificationRepository, never())
                .save(any(Notification.class));

        verifyNoInteractions(eventPublisher);
    }
    
    @Test
    void shouldThrowExceptionWhenDuplicateEventExistsButNotificationCannotBeFound() {

        String eventId = "event-123";

        when(notificationRepository.existsByEventId(eventId))
                .thenReturn(true);

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.empty());

        assertThrows(
                java.util.NoSuchElementException.class,
                () -> service.createNotification(
                        eventId,
                        NotificationType.CUSTOMER_CREATED,
                        1L,
                        "CUS-000001",
                        "john@example.com",
                        "Welcome to ICMS",
                        "Your account has been created."
                )
        );

        verify(notificationRepository).existsByEventId(eventId);
        verify(notificationRepository).findByEventId(eventId);
        verify(notificationRepository, never()).save(any(Notification.class));

        verifyNoInteractions(eventPublisher);
    }
    
    @Test
    void shouldNotPublishEventWhenSavingNotificationFails() {
        String eventId = "event-456";

        when(notificationRepository.existsByEventId(eventId))
                .thenReturn(false);

        when(notificationRepository.save(any(Notification.class)))
                .thenThrow(new RuntimeException("Database save failed"));

        assertThrows(
                RuntimeException.class,
                () -> service.createNotification(
                        eventId,
                        NotificationType.CUSTOMER_CREATED,
                        1L,
                        "CUS-000001",
                        "john@example.com",
                        "Welcome to ICMS",
                        "Your account has been created."
                )
        );

        verify(notificationRepository).existsByEventId(eventId);
        verify(notificationRepository).save(any(Notification.class));
        verifyNoInteractions(eventPublisher);
    }
    
    @Test
    void shouldPropagateExceptionWhenEventPublishingFails() {
        String eventId = "event-789";

        Notification savedNotification = new Notification();
        savedNotification.setId(1L);
        savedNotification.setEventId(eventId);
        savedNotification.setType(NotificationType.CUSTOMER_CREATED);
        savedNotification.setCustomerId(1L);
        savedNotification.setCustomerNumber("CUS-000001");
        savedNotification.setRecipientEmail("john@example.com");
        savedNotification.setSubject("Welcome to ICMS");
        savedNotification.setMessage("Your account has been created.");
        savedNotification.setStatus(NotificationStatus.PENDING);

        when(notificationRepository.existsByEventId(eventId))
                .thenReturn(false);

        when(notificationRepository.save(any(Notification.class)))
                .thenReturn(savedNotification);

        doThrow(new RuntimeException("RabbitMQ publishing failed"))
                .when(eventPublisher)
                .publishEmailNotification(savedNotification);

        assertThrows(
                RuntimeException.class,
                () -> service.createNotification(
                        eventId,
                        NotificationType.CUSTOMER_CREATED,
                        1L,
                        "CUS-000001",
                        "john@example.com",
                        "Welcome to ICMS",
                        "Your account has been created."
                )
        );

        verify(notificationRepository).existsByEventId(eventId);
        verify(notificationRepository).save(any(Notification.class));
        verify(eventPublisher).publishEmailNotification(savedNotification);
    }
}