package com.icms.notification.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.icms.notification.entity.Notification;
import com.icms.notification.enums.NotificationStatus;
import com.icms.notification.enums.NotificationType;
import com.icms.notification.event.ClaimCreatedEvent;
import com.icms.notification.event.ClaimStatusChangedEvent;
import com.icms.notification.event.ClaimUpdatedEvent;
import com.icms.notification.repository.NotificationRepository;

@SpringBootTest(properties = {
        "spring.rabbitmq.listener.simple.auto-startup=true",
        "spring.rabbitmq.listener.direct.auto-startup=true"
})
@ActiveProfiles("test")
class ClaimEventConsumerIntegrationTest {

    private static final String CREATED_QUEUE =
            "notification.claim.created.queue";

    private static final String UPDATED_QUEUE =
            "notification.claim.updated.queue";

    private static final String STATUS_QUEUE =
            "notification.claim.status.queue";

    private static final long CUSTOMER_ID = 987653L;

    private static final String CUSTOMER_NUMBER = "CUS-IT-987653";

    private static final String CUSTOMER_EMAIL =
            "claim.integration@example.com";

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private NotificationRepository notificationRepository;

    @BeforeEach
    void cleanUp() {
        notificationRepository.findByCustomerId(CUSTOMER_ID)
                .forEach(notification ->
                        notificationRepository.delete(notification));
    }

    @Test
    void shouldConsumeClaimCreatedEventAndPersistNotification() {

        ClaimCreatedEvent event = createClaimCreatedEvent();

        rabbitTemplate.convertAndSend(CREATED_QUEUE, event);

        awaitCondition(() ->
                notificationRepository.findByEventId(
                        event.getEventId().toString()
                ).isPresent()
        );

        Notification saved = notificationRepository
                .findByEventId(event.getEventId().toString())
                .orElseThrow();

        assertThat(saved.getEventId())
                .isEqualTo(event.getEventId().toString());

        assertThat(saved.getType())
                .isEqualTo(NotificationType.CLAIM_SUBMITTED);

        assertThat(saved.getCustomerId())
                .isEqualTo(CUSTOMER_ID);

        assertThat(saved.getCustomerNumber())
                .isEqualTo(CUSTOMER_NUMBER);

        assertThat(saved.getRecipientEmail())
                .isEqualTo(CUSTOMER_EMAIL);

        assertThat(saved.getSubject())
                .isEqualTo("Insurance claim submitted");

        assertThat(saved.getMessage())
                .isEqualTo(
                        "Your claim CLM-IT-987653 has been submitted successfully."
                );

        assertThat(saved.getStatus())
                .isEqualTo(NotificationStatus.PENDING);

        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldNotCreateNotificationWhenClaimIsUpdated() {

        ClaimUpdatedEvent event = createClaimUpdatedEvent();

        rabbitTemplate.convertAndSend(UPDATED_QUEUE, event);

        awaitQueueToBeConsumed(UPDATED_QUEUE);

        assertThat(notificationRepository.findByEventId(
                event.getEventId().toString()
        )).isEmpty();
    }

    @Test
    void shouldCreateUnderReviewNotification() {

        assertStatusNotification(
                "SUBMITTED",
                "UNDER_REVIEW",
                NotificationType.CLAIM_UNDER_REVIEW,
                "Your insurance claim is under review",
                "Your claim CLM-IT-987653 is now under review."
        );
    }

    @Test
    void shouldCreateApprovedNotification() {

        assertStatusNotification(
                "UNDER_REVIEW",
                "APPROVED",
                NotificationType.CLAIM_APPROVED,
                "Your insurance claim has been approved",
                "Your claim CLM-IT-987653 has been approved."
        );
    }

    @Test
    void shouldCreateRejectedNotification() {

        assertStatusNotification(
                "UNDER_REVIEW",
                "REJECTED",
                NotificationType.CLAIM_REJECTED,
                "Update regarding your insurance claim",
                "Your claim CLM-IT-987653 has been rejected."
        );
    }

    @Test
    void shouldCreateSubmittedNotificationWhenStatusChangesToSubmitted() {

        assertStatusNotification(
                "DRAFT",
                "SUBMITTED",
                NotificationType.CLAIM_SUBMITTED,
                "Insurance claim submitted",
                "Your claim CLM-IT-987653 has been submitted."
        );
    }

    @Test
    void shouldNotCreateNotificationForUnknownClaimStatus() {

        ClaimStatusChangedEvent event =
                createStatusEvent("UNDER_REVIEW", "CANCELLED");

        rabbitTemplate.convertAndSend(STATUS_QUEUE, event);

        awaitQueueToBeConsumed(STATUS_QUEUE);

        assertThat(notificationRepository.findByEventId(
                event.getEventId().toString()
        )).isEmpty();
    }

    private void assertStatusNotification(
            String oldStatus,
            String newStatus,
            NotificationType expectedType,
            String expectedSubject,
            String expectedMessage
    ) {

        ClaimStatusChangedEvent event =
                createStatusEvent(oldStatus, newStatus);

        rabbitTemplate.convertAndSend(STATUS_QUEUE, event);

        awaitCondition(() ->
                notificationRepository.findByEventId(
                        event.getEventId().toString()
                ).isPresent()
        );

        Notification saved = notificationRepository
                .findByEventId(event.getEventId().toString())
                .orElseThrow();

        assertThat(saved.getEventId())
                .isEqualTo(event.getEventId().toString());

        assertThat(saved.getType()).isEqualTo(expectedType);

        assertThat(saved.getCustomerId()).isEqualTo(CUSTOMER_ID);

        assertThat(saved.getCustomerNumber()).isEqualTo(CUSTOMER_NUMBER);

        assertThat(saved.getRecipientEmail()).isEqualTo(CUSTOMER_EMAIL);

        assertThat(saved.getSubject()).isEqualTo(expectedSubject);

        assertThat(saved.getMessage()).isEqualTo(expectedMessage);

        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);

        assertThat(saved.getCreatedAt()).isNotNull();
    }

    private ClaimCreatedEvent createClaimCreatedEvent() {

        ClaimCreatedEvent event = new ClaimCreatedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("CLAIM_CREATED");
        event.setSource("claim-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setClaimId(987653L);
        event.setClaimNumber("CLM-IT-987653");

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber(CUSTOMER_NUMBER);
        event.setCustomerName("Integration Customer");
        event.setCustomerEmail(CUSTOMER_EMAIL);

        event.setPolicyId(987653L);
        event.setPolicyNumber("POL-IT-987653");
        event.setPolicyType("Health Insurance");

        event.setClaimType("Medical");
        event.setClaimAmount(new BigDecimal("25000.00"));
        event.setDescription("Integration test claim");
        event.setIncidentDate(LocalDate.of(2026, 8, 1));
        event.setStatus("SUBMITTED");

        return event;
    }

    private ClaimUpdatedEvent createClaimUpdatedEvent() {

        ClaimUpdatedEvent event = new ClaimUpdatedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("CLAIM_UPDATED");
        event.setSource("claim-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setClaimId(987653L);
        event.setClaimNumber("CLM-IT-987653");

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber(CUSTOMER_NUMBER);
        event.setCustomerName("Integration Customer");
        event.setCustomerEmail(CUSTOMER_EMAIL);

        event.setPolicyId(987653L);
        event.setPolicyNumber("POL-IT-987653");
        event.setPolicyType("Health Insurance");

        event.setClaimType("Medical");
        event.setClaimAmount(new BigDecimal("30000.00"));
        event.setDescription("Updated integration test claim");
        event.setIncidentDate(LocalDate.of(2026, 8, 1));
        event.setStatus("UNDER_REVIEW");

        return event;
    }

    private ClaimStatusChangedEvent createStatusEvent(
            String oldStatus,
            String newStatus
    ) {

        ClaimStatusChangedEvent event = new ClaimStatusChangedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("CLAIM_STATUS_CHANGED");
        event.setSource("claim-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setClaimId(987653L);
        event.setClaimNumber("CLM-IT-987653");

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber(CUSTOMER_NUMBER);
        event.setCustomerName("Integration Customer");
        event.setCustomerEmail(CUSTOMER_EMAIL);

        event.setPolicyId(987653L);
        event.setPolicyNumber("POL-IT-987653");
        event.setPolicyType("Health Insurance");

        event.setOldStatus(oldStatus);
        event.setNewStatus(newStatus);

        return event;
    }

    private void awaitQueueToBeConsumed(String queue) {

        awaitCondition(() ->
                rabbitTemplate.execute(channel ->
                        channel.queueDeclarePassive(queue).getMessageCount() == 0
                )
        );
    }

    private void awaitCondition(BooleanSupplier condition) {

        long deadline = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(10);

        while (System.nanoTime() < deadline) {

            if (condition.getAsBoolean()) {
                return;
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

                throw new AssertionError(
                        "Interrupted while waiting for RabbitMQ consumer",
                        exception
                );
            }
        }

        assertThat(condition.getAsBoolean())
                .as("Expected the RabbitMQ consumer to process the event within 10 seconds")
                .isTrue();
    }
}