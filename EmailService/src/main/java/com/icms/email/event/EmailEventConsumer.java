package com.icms.email.event;

import com.icms.email.service.EmailService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EmailEventConsumer {

    private final EmailService emailService;

    public EmailEventConsumer(
            EmailService emailService
    ) {
        this.emailService = emailService;
    }

    @RabbitListener(
            queues = "email.notification.queue"
    )
    public void handleNotificationEmail(
            NotificationEmailEvent event
    ) {

        emailService.sendEmail(
                event.getRecipientEmail(),
                event.getSubject(),
                event.getMessage()
        );
    }
}