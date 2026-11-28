package com.icms.notification.event;

import com.icms.notification.enums.NotificationType;
import com.icms.notification.service.NotificationCreationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyEventConsumerTest {

    @Mock
    private NotificationCreationService notificationService;

    @InjectMocks
    private PolicyEventConsumer consumer;

    @Test
    void shouldCreateNotificationWhenPolicyCreated() {

        PolicyCreatedEvent event =
                createPolicyCreatedEvent();

        consumer.handlePolicyCreated(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.POLICY_CREATED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq("Insurance policy created"),
                        eq(
                                "Your Health Insurance policy "
                                        + "POL-000001"
                                        + " has been created successfully."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateNotificationWhenPolicyUpdated() {

        PolicyUpdatedEvent event =
                createPolicyUpdatedEvent();

        consumer.handlePolicyUpdated(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.POLICY_UPDATED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq("Insurance policy updated"),
                        eq(
                                "Your policy "
                                        + "POL-000001"
                                        + " has been updated successfully."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }
    
    @Test
    void shouldCreateNotificationWhenPolicyUpdateIsRequested() {
        // Arrange
        PolicyUpdateRequestedEvent event = new PolicyUpdateRequestedEvent();

        String eventId = UUID.randomUUID().toString();
        event.setEventId(eventId);
        event.setCustomerId(1L);
        event.setCustomerNumber("CUS-000001");
        event.setCustomerEmail("john@example.com");
        event.setPolicyNumber("POL-000001");

        // Act
        consumer.handlePolicyUpdateRequested(event);

        // Assert
        verify(notificationService).createNotification(
                eventId.toString(),
                NotificationType.POLICY_UPDATE_REQUESTED,
                1L,
                "CUS-000001",
                "john@example.com",
                "Insurance policy update requested",
                "Your update request for policy POL-000001 has been submitted and is awaiting approval."
        );
    }

    @Test
    void shouldCreateActivationNotification() {

        PolicyStatusChangedEvent event =
                createStatusEvent(
                        "INACTIVE",
                        "ACTIVE"
                );

        consumer.handlePolicyStatusChanged(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.POLICY_ACTIVATED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq("Insurance policy activated"),
                        eq(
                                "Your policy "
                                        + "POL-000001"
                                        + " has been activated."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateDeactivationNotification() {

        PolicyStatusChangedEvent event =
                createStatusEvent(
                        "ACTIVE",
                        "INACTIVE"
                );

        consumer.handlePolicyStatusChanged(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.POLICY_DEACTIVATED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq("Insurance policy deactivated"),
                        eq(
                                "Your policy "
                                        + "POL-000001"
                                        + " has been deactivated."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldNotCreateNotificationForUnknownStatus() {

        PolicyStatusChangedEvent event =
                createStatusEvent(
                        "ACTIVE",
                        "SUSPENDED"
                );

        consumer.handlePolicyStatusChanged(event);

        verifyNoInteractions(
                notificationService
        );
    }

    private PolicyCreatedEvent
    createPolicyCreatedEvent() {

        PolicyCreatedEvent event =
                new PolicyCreatedEvent();

        event.setEventId(UUID.randomUUID());

        event.setEventType(
                "POLICY_CREATED"
        );

        event.setSource(
                "policy-service"
        );

        event.setPolicyId(1L);
        event.setPolicyNumber(
                "POL-000001"
        );

        event.setCustomerId(1L);
        event.setCustomerNumber(
                "CUS-000001"
        );

        event.setCustomerName(
                "John Doe"
        );

        event.setCustomerEmail(
                "john@example.com"
        );

        event.setPolicyType(
                "Health Insurance"
        );

        event.setPremiumAmount(
                new BigDecimal("5000.00")
        );

        event.setCoverageAmount(
                new BigDecimal("500000.00")
        );

        event.setStartDate(
                LocalDate.of(2026, 1, 1)
        );

        event.setEndDate(
                LocalDate.of(2026, 12, 31)
        );

        event.setStatus("ACTIVE");

        return event;
    }

    private PolicyUpdatedEvent
    createPolicyUpdatedEvent() {

        PolicyUpdatedEvent event =
                new PolicyUpdatedEvent();

        event.setEventId(UUID.randomUUID());

        event.setEventType(
                "POLICY_UPDATED"
        );

        event.setSource(
                "policy-service"
        );

        event.setPolicyId(1L);
        event.setPolicyNumber(
                "POL-000001"
        );

        event.setCustomerId(1L);
        event.setCustomerNumber(
                "CUS-000001"
        );

        event.setCustomerName(
                "John Doe"
        );

        event.setCustomerEmail(
                "john@example.com"
        );

        event.setPolicyType(
                "Health Insurance"
        );

        event.setPremiumAmount(
                new BigDecimal("5000.00")
        );

        event.setCoverageAmount(
                new BigDecimal("500000.00")
        );

        event.setStartDate(
                LocalDate.of(2026, 1, 1)
        );

        event.setEndDate(
                LocalDate.of(2026, 12, 31)
        );

        event.setStatus("ACTIVE");

        return event;
    }

    private PolicyStatusChangedEvent
    createStatusEvent(
            String oldStatus,
            String newStatus
    ) {

        PolicyStatusChangedEvent event =
                new PolicyStatusChangedEvent();

        event.setEventId(UUID.randomUUID());

        event.setEventType(
                "POLICY_STATUS_CHANGED"
        );

        event.setSource(
                "policy-service"
        );

        event.setPolicyId(1L);

        event.setPolicyNumber(
                "POL-000001"
        );

        event.setCustomerId(1L);

        event.setCustomerNumber(
                "CUS-000001"
        );

        event.setCustomerName(
                "John Doe"
        );

        event.setCustomerEmail(
                "john@example.com"
        );

        event.setPolicyType(
                "Health Insurance"
        );

        event.setOldStatus(oldStatus);
        event.setNewStatus(newStatus);

        return event;
    }
}