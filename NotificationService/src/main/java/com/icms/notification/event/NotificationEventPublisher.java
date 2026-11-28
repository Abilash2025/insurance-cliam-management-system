package com.icms.notification.event;

import com.icms.notification.config.CorrelationIdUtil;
import com.icms.notification.entity.Notification;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class NotificationEventPublisher {

    private static final String NOTIFICATION_EXCHANGE =
            "notification.exchange";

    private static final String EMAIL_ROUTING_KEY =
            "notification.email";

    private final RabbitTemplate rabbitTemplate;

    public NotificationEventPublisher(
            RabbitTemplate rabbitTemplate
    ) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishEmailNotification(Notification notification) {

        String eventId = UUID.randomUUID().toString();

        NotificationEmailEvent event =
                new NotificationEmailEvent();

        event.setEventId(eventId);
        event.setEventType("NOTIFICATION_EMAIL");
        event.setSource("notification-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(
                CorrelationIdUtil.getCorrelationId()
        );

        event.setNotificationId(notification.getId());

        event.setCustomerId(notification.getCustomerId());
        event.setCustomerNumber(notification.getCustomerNumber());
        event.setRecipientEmail(notification.getRecipientEmail());

        event.setSubject(notification.getSubject());
        event.setMessage(notification.getMessage());

        rabbitTemplate.convertAndSend(
                NOTIFICATION_EXCHANGE,
                EMAIL_ROUTING_KEY,
                event,
                new CorrelationData(eventId)
        );
    }
}