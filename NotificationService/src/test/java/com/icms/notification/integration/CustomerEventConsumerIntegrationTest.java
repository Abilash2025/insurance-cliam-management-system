
package com.icms.notification.integration;

import static org.assertj.core.api.Assertions.assertThat;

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
import com.icms.notification.event.CustomerCreatedEvent;
import com.icms.notification.repository.NotificationRepository;

@SpringBootTest(properties = {
        "spring.rabbitmq.listener.simple.auto-startup=true",
        "spring.rabbitmq.listener.direct.auto-startup=true"
})
@ActiveProfiles("test")
class CustomerEventConsumerIntegrationTest {

    private static final String QUEUE =
            "notification.customer.created.queue";

    private static final long CUSTOMER_ID = 987651L;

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
    void shouldConsumeCustomerCreatedEventAndPersistNotification() {

        CustomerCreatedEvent event = new CustomerCreatedEvent();

        UUID eventId = UUID.randomUUID();

        event.setEventId(eventId);
        event.setEventType("CUSTOMER_CREATED");
        event.setSource("customer-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber("CUS-IT-987651");
        event.setFirstName("Integration");
        event.setLastName("Created");
        event.setEmail("created.integration@example.com");
        event.setPhone("9000000001");
        event.setAddress("Chennai");

        rabbitTemplate.convertAndSend(QUEUE, event);

        awaitCondition(() ->
                notificationRepository.findByEventId(eventId.toString())
                        .isPresent()
        );

        Notification saved = notificationRepository
                .findByEventId(eventId.toString())
                .orElseThrow();

        assertThat(saved.getEventId()).isEqualTo(eventId.toString());
        assertThat(saved.getType())
                .isEqualTo(NotificationType.CUSTOMER_CREATED);
        assertThat(saved.getCustomerId()).isEqualTo(CUSTOMER_ID);
        assertThat(saved.getCustomerNumber()).isEqualTo("CUS-IT-987651");
        assertThat(saved.getRecipientEmail())
                .isEqualTo("created.integration@example.com");
        assertThat(saved.getSubject()).isEqualTo("Welcome to ICMS");
        assertThat(saved.getMessage())
                .isEqualTo(
                        "Your customer account CUS-IT-987651 has been created successfully."
                );
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldNotCreateDuplicateNotificationForSameEvent() {

        CustomerCreatedEvent event = new CustomerCreatedEvent();

        UUID eventId = UUID.randomUUID();

        event.setEventId(eventId);
        event.setEventType("CUSTOMER_CREATED");
        event.setSource("customer-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setCustomerId(CUSTOMER_ID);
        event.setCustomerNumber("CUS-IT-987651");
        event.setFirstName("Integration");
        event.setLastName("Duplicate");
        event.setEmail("duplicate.integration@example.com");
        event.setPhone("9000000002");
        event.setAddress("Chennai");

        // Publish the same event twice.
        rabbitTemplate.convertAndSend(QUEUE, event);
        rabbitTemplate.convertAndSend(QUEUE, event);

        awaitCondition(() ->
                notificationRepository.findByEventId(eventId.toString())
                        .isPresent()
        );

        // Wait for both deliveries to be processed.
        awaitCondition(() ->
                rabbitTemplate.execute(channel ->
                        channel.queueDeclarePassive(QUEUE).getMessageCount() == 0
                )
        );

        var notifications = notificationRepository
                .findByCustomerId(CUSTOMER_ID)
                .stream()
                .filter(notification ->
                        eventId.toString().equals(notification.getEventId()))
                .toList();

        assertThat(notifications).hasSize(1);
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
