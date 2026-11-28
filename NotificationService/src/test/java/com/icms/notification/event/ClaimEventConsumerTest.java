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
class ClaimEventConsumerTest {

    @Mock
    private NotificationCreationService notificationService;

    @InjectMocks
    private ClaimEventConsumer consumer;

    @Test
    void shouldCreateNotificationWhenClaimCreated() {

        ClaimCreatedEvent event =
                createClaimCreatedEvent();

        consumer.handleClaimCreated(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.CLAIM_SUBMITTED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq("Insurance claim submitted"),
                        eq(
                                "Your claim "
                                        + "CLM-000001"
                                        + " has been submitted successfully."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateUnderReviewNotification() {

        ClaimStatusChangedEvent event =
                createStatusEvent(
                        "SUBMITTED",
                        "UNDER_REVIEW"
                );

        consumer.handleClaimStatusChanged(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.CLAIM_UNDER_REVIEW),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq(
                                "Your insurance claim is under review"
                        ),
                        eq(
                                "Your claim "
                                        + "CLM-000001"
                                        + " is now under review."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateApprovedNotification() {

        ClaimStatusChangedEvent event =
                createStatusEvent(
                        "UNDER_REVIEW",
                        "APPROVED"
                );

        consumer.handleClaimStatusChanged(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.CLAIM_APPROVED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq(
                                "Your insurance claim has been approved"
                        ),
                        eq(
                                "Your claim "
                                        + "CLM-000001"
                                        + " has been approved."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateRejectedNotification() {

        ClaimStatusChangedEvent event =
                createStatusEvent(
                        "UNDER_REVIEW",
                        "REJECTED"
                );

        consumer.handleClaimStatusChanged(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.CLAIM_REJECTED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq(
                                "Update regarding your insurance claim"
                        ),
                        eq(
                                "Your claim "
                                        + "CLM-000001"
                                        + " has been rejected."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldCreateSubmittedNotificationWhenClaimStatusChangesToSubmitted() {

        ClaimStatusChangedEvent event =
                createStatusEvent(
                        "DRAFT",
                        "SUBMITTED"
                );

        consumer.handleClaimStatusChanged(event);

        verify(notificationService)
                .createNotification(
                        eq(event.getEventId().toString()),
                        eq(NotificationType.CLAIM_SUBMITTED),
                        eq(1L),
                        eq("CUS-000001"),
                        eq("john@example.com"),
                        eq("Insurance claim submitted"),
                        eq(
                                "Your claim "
                                        + "CLM-000001"
                                        + " has been submitted."
                        )
                );

        verifyNoMoreInteractions(
                notificationService
        );
    }

    @Test
    void shouldNotCreateNotificationForUnknownStatus() {

        ClaimStatusChangedEvent event =
                createStatusEvent(
                        "UNDER_REVIEW",
                        "CANCELLED"
                );

        consumer.handleClaimStatusChanged(event);

        verifyNoInteractions(
                notificationService
        );
    }

    @Test
    void shouldNotCreateNotificationWhenClaimIsUpdated() {

        ClaimUpdatedEvent event =
                createClaimUpdatedEvent();

        consumer.handleClaimUpdated(event);

        verifyNoInteractions(
                notificationService
        );
    }

    private ClaimCreatedEvent createClaimCreatedEvent() {

        ClaimCreatedEvent event =
                new ClaimCreatedEvent();

        event.setEventId(UUID.randomUUID());

        event.setEventType(
                "CLAIM_CREATED"
        );

        event.setSource(
                "claim-service"
        );

        event.setClaimId(1L);

        event.setClaimNumber(
                "CLM-000001"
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

        event.setPolicyId(1L);

        event.setPolicyNumber(
                "POL-000001"
        );

        event.setPolicyType(
                "Health Insurance"
        );

        event.setClaimType(
                "Medical"
        );

        event.setClaimAmount(
                new BigDecimal("25000.00")
        );

        event.setDescription(
                "Hospitalization expenses"
        );

        event.setIncidentDate(
                LocalDate.of(2026, 8, 1)
        );

        event.setStatus(
                "SUBMITTED"
        );

        return event;
    }

    private ClaimUpdatedEvent createClaimUpdatedEvent() {

        ClaimUpdatedEvent event =
                new ClaimUpdatedEvent();

        event.setEventId(UUID.randomUUID());

        event.setEventType(
                "CLAIM_UPDATED"
        );

        event.setSource(
                "claim-service"
        );

        event.setClaimId(1L);

        event.setClaimNumber(
                "CLM-000001"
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

        event.setPolicyId(1L);

        event.setPolicyNumber(
                "POL-000001"
        );

        event.setPolicyType(
                "Health Insurance"
        );

        event.setClaimType(
                "Medical"
        );

        event.setClaimAmount(
                new BigDecimal("25000.00")
        );

        event.setDescription(
                "Hospitalization expenses"
        );

        event.setIncidentDate(
                LocalDate.of(2026, 8, 1)
        );

        event.setStatus(
                "SUBMITTED"
        );

        return event;
    }

    private ClaimStatusChangedEvent createStatusEvent(
            String oldStatus,
            String newStatus
    ) {

        ClaimStatusChangedEvent event =
                new ClaimStatusChangedEvent();

        event.setEventId(
                UUID.randomUUID()
        );

        event.setEventType(
                "CLAIM_STATUS_CHANGED"
        );

        event.setSource(
                "claim-service"
        );

        event.setClaimId(1L);

        event.setClaimNumber(
                "CLM-000001"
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

        event.setPolicyId(1L);

        event.setPolicyNumber(
                "POL-000001"
        );

        event.setPolicyType(
                "Health Insurance"
        );

        event.setOldStatus(oldStatus);
        event.setNewStatus(newStatus);

        return event;
    }
}