package com.icms.notification.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.icms.notification.config.RabbitMQConfig;
import com.icms.notification.entity.Notification;
import com.icms.notification.enums.NotificationStatus;
import com.icms.notification.enums.NotificationType;
import com.icms.notification.event.NotificationEmailEvent;
import com.icms.notification.event.NotificationEventPublisher;

@SpringBootTest
@ActiveProfiles("test")
class NotificationEventPublisherIntegrationTest {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @Autowired
    private NotificationEventPublisher notificationEventPublisher;

    private String testQueueName;

    @BeforeEach
    void setUp() {
        testQueueName = "test.notification.events." + UUID.randomUUID();

        Queue testQueue = new Queue(testQueueName, false, true, true);

        TopicExchange exchange = new TopicExchange(
                RabbitMQConfig.NOTIFICATION_EXCHANGE, true, false);

        rabbitAdmin.declareExchange(exchange);
        rabbitAdmin.declareQueue(testQueue);

        rabbitAdmin.declareBinding(
                BindingBuilder.bind(testQueue)
                        .to(exchange)
                        .with("notification.email"));
    }

    @AfterEach
    void tearDown() {
        if (testQueueName != null) {
            rabbitAdmin.deleteQueue(testQueueName);
        }
    }

    @Test
    void shouldPublishEmailNotificationEventToRabbitMQ() {
        Notification notification = new Notification();

        notification.setId(987654L);
        notification.setEventId("notification-rmq-" + UUID.randomUUID());
        notification.setType(NotificationType.CUSTOMER_CREATED);
        notification.setCustomerId(987654L);
        notification.setCustomerNumber("CUS-RMQ-987654");
        notification.setRecipientEmail(
                "rabbitmq.integration@example.com");
        notification.setSubject("Notification integration test");
        notification.setMessage(
                "Testing notification email event delivery.");
        notification.setStatus(NotificationStatus.PENDING);

        notificationEventPublisher.publishEmailNotification(notification);

        Message message = rabbitTemplate.receive(
                testQueueName,
                Duration.ofSeconds(10).toMillis());

        assertThat(message)
                .as("NotificationEmailEvent should reach the bound queue")
                .isNotNull();

        JacksonJsonMessageConverter converter =
                new JacksonJsonMessageConverter();

        DefaultJacksonJavaTypeMapper typeMapper =
                new DefaultJacksonJavaTypeMapper();

        typeMapper.setTrustedPackages("com.icms.notification.event");
        converter.setJavaTypeMapper(typeMapper);

        Object payload = converter.fromMessage(message);

        assertThat(payload).isInstanceOf(NotificationEmailEvent.class);

        NotificationEmailEvent event = (NotificationEmailEvent) payload;

        assertThat(event.getEventId()).isNotBlank();
        assertThat(event.getEventType()).isEqualTo("NOTIFICATION_EMAIL");
        assertThat(event.getSource()).isEqualTo("notification-service");
        assertThat(event.getTimestamp()).isNotNull();
        assertThat(event.getNotificationId()).isEqualTo(987654L);
        assertThat(event.getCustomerId()).isEqualTo(987654L);
        assertThat(event.getCustomerNumber()).isEqualTo("CUS-RMQ-987654");
        assertThat(event.getRecipientEmail())
                .isEqualTo("rabbitmq.integration@example.com");
        assertThat(event.getSubject())
                .isEqualTo("Notification integration test");
        assertThat(event.getMessage())
                .isEqualTo("Testing notification email event delivery.");
    }
}
