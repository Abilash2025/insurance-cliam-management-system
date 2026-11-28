package com.icms.email.integration;

import com.icms.email.config.RabbitMQConfig;
import com.icms.email.event.NotificationEmailEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
		"management.health.mail.enabled=false"
})
@ActiveProfiles("test")
class EmailEventConsumerIntegrationTest {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @MockitoBean
    private JavaMailSender mailSender;

    @BeforeEach
    void setUp() {
        rabbitAdmin.purgeQueue(
                RabbitMQConfig.EMAIL_QUEUE,
                true
        );

        rabbitAdmin.purgeQueue(
                RabbitMQConfig.EMAIL_DLQ,
                true
        );

        reset(mailSender);
    }

    @Test
    void shouldConsumeNotificationEventAndSendEmail() {

        NotificationEmailEvent event = createEvent();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTIFICATION_EXCHANGE,
                RabbitMQConfig.NOTIFICATION_EMAIL_ROUTING_KEY,
                event
        );

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender, timeout(10000).times(1))
                .send(captor.capture());

        SimpleMailMessage sentEmail = captor.getValue();

        assertEquals(
                "test@example.com",
                sentEmail.getFrom()
        );

        assertEquals(
                "customer@example.com",
                sentEmail.getTo()[0]
        );

        assertEquals(
                "Policy Created",
                sentEmail.getSubject()
        );

        assertEquals(
                "Your insurance policy has been created successfully.",
                sentEmail.getText()
        );
    }

    @Test
    void shouldRetryAndSendFailedEmailToDeadLetterQueue() {

        doThrow(new MailSendException("SMTP server unavailable"))
                .when(mailSender)
                .send(any(SimpleMailMessage.class));

        NotificationEmailEvent event = createEvent();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTIFICATION_EXCHANGE,
                RabbitMQConfig.NOTIFICATION_EMAIL_ROUTING_KEY,
                event
        );

        // Three total attempts: initial attempt + two retries.
        verify(mailSender, timeout(20000).times(3))
                .send(any(SimpleMailMessage.class));

        Message deadLetterMessage =
                rabbitTemplate.receive(
                        RabbitMQConfig.EMAIL_DLQ,
                        20000
                );

        assertNotNull(
                deadLetterMessage,
                "Failed email event should be routed to the DLQ"
        );
    }

    private NotificationEmailEvent createEvent() {

        NotificationEmailEvent event =
                new NotificationEmailEvent();

        event.setEventId(UUID.randomUUID().toString());
        event.setEventType("NOTIFICATION_EMAIL");
        event.setSource("NotificationService");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(UUID.randomUUID().toString());

        event.setNotificationId(1001L);
        event.setCustomerId(101L);
        event.setCustomerNumber("CUST-101");

        event.setRecipientEmail("customer@example.com");
        event.setSubject("Policy Created");
        event.setMessage(
                "Your insurance policy has been created successfully."
        );

        return event;
    }
}