package com.icms.notification.event;

import com.icms.notification.enums.NotificationType;
import com.icms.notification.service.NotificationCreationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ClaimEventConsumer {

    private final NotificationCreationService notificationService;

    public ClaimEventConsumer(
            NotificationCreationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    @RabbitListener(
            queues = "notification.claim.created.queue"
    )
    public void handleClaimCreated(
            ClaimCreatedEvent event
    ) {

        notificationService.createNotification(
                event.getEventId().toString(),
                NotificationType.CLAIM_SUBMITTED,
                event.getCustomerId(),
                event.getCustomerNumber(),
                event.getCustomerEmail(),
                "Insurance claim submitted",
                "Your claim "
                        + event.getClaimNumber()
                        + " has been submitted successfully."
        );
    }

    @RabbitListener(
            queues = "notification.claim.updated.queue"
    )
    public void handleClaimUpdated(
            ClaimUpdatedEvent event
    ) {

        // Intentionally no notification.
        //
        // Claim updates do not represent a customer-facing
        // lifecycle transition that requires an email.
    }

    @RabbitListener(
            queues = "notification.claim.status.queue"
    )
    public void handleClaimStatusChanged(
            ClaimStatusChangedEvent event
    ) {

        NotificationType notificationType;
        String subject;
        String message;

        switch (event.getNewStatus()) {

            case "UNDER_REVIEW":

                notificationType =
                        NotificationType.CLAIM_UNDER_REVIEW;

                subject =
                        "Your insurance claim is under review";

                message =
                        "Your claim "
                                + event.getClaimNumber()
                                + " is now under review.";

                break;

            case "APPROVED":

                notificationType =
                        NotificationType.CLAIM_APPROVED;

                subject =
                        "Your insurance claim has been approved";

                message =
                        "Your claim "
                                + event.getClaimNumber()
                                + " has been approved.";

                break;

            case "REJECTED":

                notificationType =
                        NotificationType.CLAIM_REJECTED;

                subject =
                        "Update regarding your insurance claim";

                message =
                        "Your claim "
                                + event.getClaimNumber()
                                + " has been rejected.";

                break;

            case "SUBMITTED":

                notificationType =
                        NotificationType.CLAIM_SUBMITTED;

                subject =
                        "Insurance claim submitted";

                message =
                        "Your claim "
                                + event.getClaimNumber()
                                + " has been submitted.";

                break;

            default:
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