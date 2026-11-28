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
import com.icms.notification.event.PolicyCreatedEvent;
import com.icms.notification.event.PolicyStatusChangedEvent;
import com.icms.notification.event.PolicyUpdateRequestedEvent;
import com.icms.notification.event.PolicyUpdatedEvent;
import com.icms.notification.repository.NotificationRepository;

@SpringBootTest
@ActiveProfiles("test")
class PolicyEventConsumerIntegrationTest {

    private static final long CUSTOMER_ID = 987652L;

    private static final String CUSTOMER_NUMBER = "CUS-IT-987652";

    private static final String CUSTOMER_EMAIL =
            "policy.integration@example.com";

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

    // --------------------------------------------------
    // POLICY CREATED
    // --------------------------------------------------

    @Test
    void shouldConsumePolicyCreatedEventAndPersistNotification() {

        PolicyCreatedEvent event = createPolicyCreatedEvent();

        rabbitTemplate.convertAndSend(
                "notification.policy.created.queue",
                event
        );

        String eventId = event.getEventId().toString();

        awaitCondition(() ->
                notificationRepository.findByEventId(eventId).isPresent()
        );

        Notification saved = notificationRepository
                .findByEventId(eventId)
                .orElseThrow();

        assertThat(saved.getEventId()).isEqualTo(eventId);
        assertThat(saved.getType())
                .isEqualTo(NotificationType.POLICY_CREATED);
        assertThat(saved.getCustomerId()).isEqualTo(CUSTOMER_ID);
        assertThat(saved.getCustomerNumber()).isEqualTo(CUSTOMER_NUMBER);
        assertThat(saved.getRecipientEmail()).isEqualTo(CUSTOMER_EMAIL);
        assertThat(saved.getSubject())
                .isEqualTo("Insurance policy created");
        assertThat(saved.getMessage())
                .isEqualTo(
                        "Your Health Insurance policy POL-IT-987652 has been created successfully."
                );
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    // --------------------------------------------------
    // POLICY UPDATED
    // --------------------------------------------------

    @Test
    void shouldConsumePolicyUpdatedEventAndPersistNotification() {

        PolicyUpdatedEvent event = createPolicyUpdatedEvent();

        rabbitTemplate.convertAndSend(
                "notification.policy.updated.queue",
                event
        );

        String eventId = event.getEventId().toString();

        awaitCondition(() ->
                notificationRepository.findByEventId(eventId).isPresent()
        );

        Notification saved = notificationRepository
                .findByEventId(eventId)
                .orElseThrow();

        assertThat(saved.getEventId()).isEqualTo(eventId);
        assertThat(saved.getType())
                .isEqualTo(NotificationType.POLICY_UPDATED);
        assertThat(saved.getCustomerId()).isEqualTo(CUSTOMER_ID);
        assertThat(saved.getCustomerNumber()).isEqualTo(CUSTOMER_NUMBER);
        assertThat(saved.getRecipientEmail()).isEqualTo(CUSTOMER_EMAIL);
        assertThat(saved.getSubject())
                .isEqualTo("Insurance policy updated");
        assertThat(saved.getMessage())
                .isEqualTo(
                        "Your policy POL-IT-987652 has been updated successfully."
                );
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    // --------------------------------------------------
    // POLICY UPDATE REQUESTED
    // --------------------------------------------------

    @Test
    void shouldConsumePolicyUpdateRequestedEventAndPersistNotification() {

        PolicyUpdateRequestedEvent event =
                createPolicyUpdateRequestedEvent();

        rabbitTemplate.convertAndSend(
                "notification.policy.updated.requested.queue",
                event
        );

        String eventId = event.getEventId();

        awaitCondition(() ->
                notificationRepository.findByEventId(eventId).isPresent()
        );

        Notification saved = notificationRepository
                .findByEventId(eventId)
                .orElseThrow();

        assertThat(saved.getEventId()).isEqualTo(eventId);
        assertThat(saved.getType())
                .isEqualTo(NotificationType.POLICY_UPDATE_REQUESTED);
        assertThat(saved.getCustomerId()).isEqualTo(CUSTOMER_ID);
        assertThat(saved.getCustomerNumber()).isEqualTo(CUSTOMER_NUMBER);
        assertThat(saved.getRecipientEmail()).isEqualTo(CUSTOMER_EMAIL);
        assertThat(saved.getSubject())
                .isEqualTo("Insurance policy update requested");
        assertThat(saved.getMessage())
                .isEqualTo(
                        "Your update request for policy POL-IT-987652 has been submitted and is awaiting approval."
                );
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    // --------------------------------------------------
    // POLICY ACTIVATED
    // --------------------------------------------------

    @Test
    void shouldConsumePolicyActivationEventAndPersistNotification() {

        PolicyStatusChangedEvent event =
                createPolicyStatusChangedEvent("INACTIVE", "ACTIVE");

        rabbitTemplate.convertAndSend(
                "notification.policy.status.queue",
                event
        );

        String eventId = event.getEventId().toString();

        awaitCondition(() ->
                notificationRepository.findByEventId(eventId).isPresent()
        );

        Notification saved = notificationRepository
                .findByEventId(eventId)
                .orElseThrow();

        assertThat(saved.getEventId()).isEqualTo(eventId);
        assertThat(saved.getType())
                .isEqualTo(NotificationType.POLICY_ACTIVATED);
        assertThat(saved.getCustomerId()).isEqualTo(CUSTOMER_ID);
        assertThat(saved.getCustomerNumber()).isEqualTo(CUSTOMER_NUMBER);
        assertThat(saved.getRecipientEmail()).isEqualTo(CUSTOMER_EMAIL);
        assertThat(saved.getSubject())
                .isEqualTo("Insurance policy activated");
        assertThat(saved.getMessage())
                .isEqualTo(
                        "Your policy POL-IT-987652 has been activated."
                );
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    // --------------------------------------------------
    // POLICY DEACTIVATED
    // --------------------------------------------------

    @Test
    void shouldConsumePolicyDeactivationEventAndPersistNotification() {

        PolicyStatusChangedEvent event =
                createPolicyStatusChangedEvent("ACTIVE", "INACTIVE");

        rabbitTemplate.convertAndSend(
                "notification.policy.status.queue",
                event
        );

        String eventId = event.getEventId().toString();

        awaitCondition(() ->
                notificationRepository.findByEventId(eventId).isPresent()
        );

        Notification saved = notificationRepository
                .findByEventId(eventId)
                .orElseThrow();

        assertThat(saved.getEventId()).isEqualTo(eventId);
        assertThat(saved.getType())
                .isEqualTo(NotificationType.POLICY_DEACTIVATED);
        assertThat(saved.getCustomerId()).isEqualTo(CUSTOMER_ID);
        assertThat(saved.getCustomerNumber()).isEqualTo(CUSTOMER_NUMBER);
        assertThat(saved.getRecipientEmail()).isEqualTo(CUSTOMER_EMAIL);
        assertThat(saved.getSubject())
                .isEqualTo("Insurance policy deactivated");
        assertThat(saved.getMessage())
                .isEqualTo(
                        "Your policy POL-IT-987652 has been deactivated."
                );
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    // --------------------------------------------------
    // UNKNOWN POLICY STATUS
    // --------------------------------------------------

    @Test
    void shouldNotCreateNotificationForUnknownPolicyStatus() {

        PolicyStatusChangedEvent event =
                createPolicyStatusChangedEvent("ACTIVE", "SUSPENDED");

        rabbitTemplate.convertAndSend(
                "notification.policy.status.queue",
                event
        );

        awaitCondition(() ->
                rabbitTemplate.execute(channel ->
                        channel.queueDeclarePassive(
                                "notification.policy.status.queue"
                        ).getMessageCount() == 0
                )
        );

        assertThat(
                notificationRepository.findByEventId(
                        event.getEventId().toString()
                )
        ).isEmpty();
    }

    // --------------------------------------------------
    // EVENT FACTORIES
    // --------------------------------------------------

    private PolicyCreatedEvent createPolicyCreatedEvent() {

        PolicyCreatedEvent event = new PolicyCreatedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_CREATED");
        event.setSource("policy-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setPolicyId(987652L);
        event.setPolicyNumber("POL-IT-987652");

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber(CUSTOMER_NUMBER);
        event.setCustomerName("Integration Test");
        event.setCustomerEmail(CUSTOMER_EMAIL);

        event.setPolicyType("Health Insurance");
        event.setPremiumAmount(new BigDecimal("5000.00"));
        event.setCoverageAmount(new BigDecimal("500000.00"));

        event.setStartDate(LocalDate.of(2026, 1, 1));
        event.setEndDate(LocalDate.of(2027, 1, 1));

        event.setStatus("ACTIVE");

        return event;
    }

    private PolicyUpdatedEvent createPolicyUpdatedEvent() {

        PolicyUpdatedEvent event = new PolicyUpdatedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_UPDATED");
        event.setSource("policy-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setPolicyId(987652L);
        event.setPolicyNumber("POL-IT-987652");

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber(CUSTOMER_NUMBER);
        event.setCustomerName("Integration Test");
        event.setCustomerEmail(CUSTOMER_EMAIL);

        event.setPolicyType("Health Insurance");
        event.setPremiumAmount(new BigDecimal("6000.00"));
        event.setCoverageAmount(new BigDecimal("600000.00"));

        event.setStartDate(LocalDate.of(2026, 2, 1));
        event.setEndDate(LocalDate.of(2027, 2, 1));

        event.setStatus("ACTIVE");

        return event;
    }

    private PolicyUpdateRequestedEvent createPolicyUpdateRequestedEvent() {

        PolicyUpdateRequestedEvent event =
                new PolicyUpdateRequestedEvent();

        event.setEventId(UUID.randomUUID().toString());
        event.setEventType("POLICY_UPDATE_REQUESTED");
        event.setSource("policy-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setPolicyId(987652L);
        event.setPolicyNumber("POL-IT-987652");

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber(CUSTOMER_NUMBER);
        event.setCustomerName("Integration Test");
        event.setCustomerEmail(CUSTOMER_EMAIL);

        event.setPolicyType("LIFE");
        event.setPremiumAmount(new BigDecimal("7000.00"));
        event.setCoverageAmount(new BigDecimal("700000.00"));

        event.setStartDate(LocalDate.of(2027, 1, 1));
        event.setEndDate(LocalDate.of(2028, 1, 1));

        event.setStatus("ACTIVE");

        return event;
    }

    private PolicyStatusChangedEvent createPolicyStatusChangedEvent(
            String oldStatus,
            String newStatus
    ) {

        PolicyStatusChangedEvent event =
                new PolicyStatusChangedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_STATUS_CHANGED");
        event.setSource("policy-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setPolicyId(987652L);
        event.setPolicyNumber("POL-IT-987652");

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber(CUSTOMER_NUMBER);
        event.setCustomerName("Integration Test");
        event.setCustomerEmail(CUSTOMER_EMAIL);

        event.setPolicyType("Health Insurance");

        event.setOldStatus(oldStatus);
        event.setNewStatus(newStatus);

        return event;
    }

    // --------------------------------------------------
    // WAIT HELPER
    // --------------------------------------------------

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
                .as(
                        "Expected RabbitMQ consumer to process the event within 10 seconds"
                )
                .isTrue();
    }
}