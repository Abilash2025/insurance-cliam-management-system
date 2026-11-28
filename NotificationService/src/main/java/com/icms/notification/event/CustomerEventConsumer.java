package com.icms.notification.event;

import com.icms.notification.enums.NotificationType;
import com.icms.notification.service.NotificationCreationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CustomerEventConsumer {

    private final NotificationCreationService notificationService;

    public CustomerEventConsumer(
            NotificationCreationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    @RabbitListener(
            queues = "notification.customer.created.queue"
    )
    public void handleCustomerCreated(
            CustomerCreatedEvent event
    ) {

        notificationService.createNotification(
                event.getEventId().toString(),
                NotificationType.CUSTOMER_CREATED,
                event.getCustomerId(),
                event.getCustomerNumber(),
                event.getEmail(),
                "Welcome to ICMS",
                "Your customer account "
                        + event.getCustomerNumber()
                        + " has been created successfully."
        );
    }

    @RabbitListener(
            queues = "notification.customer.updated.queue"
    )
    public void handleCustomerUpdated(
            CustomerUpdatedEvent event
    ) {

        notificationService.createNotification(
                event.getEventId().toString(),
                NotificationType.CUSTOMER_UPDATED,
                event.getCustomerId(),
                event.getCustomerNumber(),
                event.getEmail(),
                "Customer details updated",
                "Your customer details have been updated successfully."
        );
    }

    @RabbitListener(
            queues = "notification.customer.status.queue"
    )
    public void handleCustomerStatusChanged(
            CustomerStatusChangedEvent event
    ) {

        NotificationType notificationType;
        String subject;
        String message;

        if ("ACTIVE".equals(event.getNewStatus())) {

            notificationType =
                    NotificationType.CUSTOMER_ACTIVATED;

            subject = "Customer account activated";

            message =
                    "Your customer account "
                            + event.getCustomerNumber()
                            + " has been activated.";

        } else if ("INACTIVE".equals(event.getNewStatus())) {

            notificationType =
                    NotificationType.CUSTOMER_DEACTIVATED;

            subject = "Customer account deactivated";

            message =
                    "Your customer account "
                            + event.getCustomerNumber()
                            + " has been deactivated.";

        } else {

            return;
        }

        notificationService.createNotification(
                event.getEventId().toString(),
                notificationType,
                event.getCustomerId(),
                event.getCustomerNumber(),
                event.getEmail(),
                subject,
                message
        );
    }
}