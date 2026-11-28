package com.icms.notification.event;

import com.icms.notification.enums.NotificationType;
import com.icms.notification.service.NotificationCreationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerEventConsumerTest {

    @Mock
    private NotificationCreationService notificationService;

    @InjectMocks
    private CustomerEventConsumer consumer;

    @Test
    void shouldCreateNotificationWhenCustomerCreated() {

        CustomerCreatedEvent event =
                createCustomerCreatedEvent();

        consumer.handleCustomerCreated(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.CUSTOMER_CREATED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq("Welcome to ICMS"),
                        eq(
                                "Your customer account "
                                        + "CUS-000001"
                                        + " has been created successfully."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateNotificationWhenCustomerUpdated() {

        CustomerUpdatedEvent event =
                createCustomerUpdatedEvent();

        consumer.handleCustomerUpdated(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.CUSTOMER_UPDATED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq("Customer details updated"),
                        eq(
                                "Your customer details "
                                        + "have been updated successfully."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateActivationNotification() {

        CustomerStatusChangedEvent event =
                createStatusEvent(
                        "INACTIVE",
                        "ACTIVE"
                );

        consumer.handleCustomerStatusChanged(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(
                                NotificationType.CUSTOMER_ACTIVATED
                        ),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq(
                                "Customer account activated"
                        ),
                        eq(
                                "Your customer account "
                                        + "CUS-000001"
                                        + " has been activated."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateDeactivationNotification() {

        CustomerStatusChangedEvent event =
                createStatusEvent(
                        "ACTIVE",
                        "INACTIVE"
                );

        consumer.handleCustomerStatusChanged(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(
                                NotificationType.CUSTOMER_DEACTIVATED
                        ),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq(
                                "Customer account deactivated"
                        ),
                        eq(
                                "Your customer account "
                                        + "CUS-000001"
                                        + " has been deactivated."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldNotCreateNotificationForUnknownStatus() {

        CustomerStatusChangedEvent event =
                createStatusEvent(
                        "ACTIVE",
                        "SUSPENDED"
                );

        consumer.handleCustomerStatusChanged(event);

        verifyNoInteractions(
                notificationService
        );
    }

    private CustomerCreatedEvent
    createCustomerCreatedEvent() {

        CustomerCreatedEvent event =
                new CustomerCreatedEvent();

        event.setEventId(
                UUID.randomUUID()
        );

        event.setEventType(
                "CUSTOMER_CREATED"
        );

        event.setSource(
                "customer-service"
        );

        event.setCustomerId(1L);

        event.setCustomerNumber(
                "CUS-000001"
        );

        event.setFirstName("John");
        event.setLastName("Doe");

        event.setEmail(
                "john@example.com"
        );

        event.setPhone(
                "9876543210"
        );

        event.setAddress(
                "Chennai"
        );

        return event;
    }

    private CustomerUpdatedEvent
    createCustomerUpdatedEvent() {

        CustomerUpdatedEvent event =
                new CustomerUpdatedEvent();

        event.setEventId(
                UUID.randomUUID()
        );

        event.setEventType(
                "CUSTOMER_UPDATED"
        );

        event.setSource(
                "customer-service"
        );

        event.setCustomerId(1L);

        event.setCustomerNumber(
                "CUS-000001"
        );

        event.setFirstName("John");
        event.setLastName("Doe");

        event.setEmail(
                "john@example.com"
        );

        event.setPhone(
                "9876543210"
        );

        event.setAddress(
                "Chennai"
        );

        return event;
    }

    private CustomerStatusChangedEvent
    createStatusEvent(
            String oldStatus,
            String newStatus
    ) {

        CustomerStatusChangedEvent event =
                new CustomerStatusChangedEvent();

        event.setEventId(
                UUID.randomUUID()
        );

        event.setEventType(
                "CUSTOMER_STATUS_CHANGED"
        );

        event.setSource(
                "customer-service"
        );

        event.setCustomerId(1L);

        event.setCustomerNumber(
                "CUS-000001"
        );

        event.setEmail(
                "john@example.com"
        );

        event.setOldStatus(oldStatus);
        event.setNewStatus(newStatus);

        return event;
    }
}