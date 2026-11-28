package com.icms.notification.event;

import com.icms.notification.enums.NotificationType;
import com.icms.notification.service.NotificationCreationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PolicyEventConsumer {

    private final NotificationCreationService notificationService;

    public PolicyEventConsumer(
            NotificationCreationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    @RabbitListener(
            queues = "notification.policy.created.queue"
    )
    public void handlePolicyCreated(
            PolicyCreatedEvent event
    ) {

        notificationService.createNotification(
                event.getEventId().toString(),
                NotificationType.POLICY_CREATED,
                event.getCustomerId(),
                event.getCustomerNumber(),
                event.getCustomerEmail(),
                "Insurance policy created",
                "Your "
                        + event.getPolicyType()
                        + " policy "
                        + event.getPolicyNumber()
                        + " has been created successfully."
        );
    }

    @RabbitListener(
            queues = "notification.policy.updated.queue"
    )
    public void handlePolicyUpdated(
            PolicyUpdatedEvent event
    ) {

        notificationService.createNotification(
                event.getEventId().toString(),
                NotificationType.POLICY_UPDATED,
                event.getCustomerId(),
                event.getCustomerNumber(),
                event.getCustomerEmail(),
                "Insurance policy updated",
                "Your policy "
                        + event.getPolicyNumber()
                        + " has been updated successfully."
        );
    }
    
    @RabbitListener(
            queues = "notification.policy.updated.requested.queue"
    )
    public void handlePolicyUpdateRequested(
            PolicyUpdateRequestedEvent event
    ) {
        notificationService.createNotification(
                event.getEventId().toString(),
                NotificationType.POLICY_UPDATE_REQUESTED,
                event.getCustomerId(),
                event.getCustomerNumber(),
                event.getCustomerEmail(),
                "Insurance policy update requested",
                "Your update request for policy "
                        + event.getPolicyNumber()
                        + " has been submitted and is awaiting approval."
        );
    }

    @RabbitListener(
            queues = "notification.policy.status.queue"
    )
    public void handlePolicyStatusChanged(
            PolicyStatusChangedEvent event
    ) {

        NotificationType notificationType;
        String subject;
        String message;

        if ("ACTIVE".equals(event.getNewStatus())) {

            notificationType =
                    NotificationType.POLICY_ACTIVATED;

            subject =
                    "Insurance policy activated";

            message =
                    "Your policy "
                            + event.getPolicyNumber()
                            + " has been activated.";

        } else if ("INACTIVE".equals(event.getNewStatus())) {

            notificationType =
                    NotificationType.POLICY_DEACTIVATED;

            subject =
                    "Insurance policy deactivated";

            message =
                    "Your policy "
                            + event.getPolicyNumber()
                            + " has been deactivated.";

        } else {

            return;
        }

        notificationService.createNotification(
                event.getEventId().toString(),
                notificationType,
                event.getCustomerId(),
                event.getCustomerNumber(),
                event.getCustomerEmail(),
                subject,
                message
        );
    }
}