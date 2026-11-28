package com.icms.notification.service;

import com.icms.notification.entity.Notification;
import com.icms.notification.enums.NotificationStatus;
import com.icms.notification.enums.NotificationType;
import com.icms.notification.event.NotificationEventPublisher;
import com.icms.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationCreationServiceImpl
        implements NotificationCreationService {

    private final NotificationRepository notificationRepository;
    private final NotificationEventPublisher eventPublisher;

    public NotificationCreationServiceImpl(
            NotificationRepository notificationRepository,
            NotificationEventPublisher eventPublisher
    ) {
        this.notificationRepository = notificationRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public Notification createNotification(
            String eventId,
            NotificationType type,
            Long customerId,
            String customerNumber,
            String recipientEmail,
            String subject,
            String message
    ) {

        /*
         * Idempotency check.
         */
        if (notificationRepository.existsByEventId(eventId)) {

            return notificationRepository
                    .findByEventId(eventId)
                    .orElseThrow();
        }

        Notification notification = new Notification();

        notification.setEventId(eventId);
        notification.setType(type);
        notification.setCustomerId(customerId);
        notification.setCustomerNumber(customerNumber);
        notification.setRecipientEmail(recipientEmail);
        notification.setSubject(subject);
        notification.setMessage(message);
        notification.setStatus(NotificationStatus.PENDING);

        Notification saved =
                notificationRepository.save(notification);

        eventPublisher.publishEmailNotification(saved);

        return saved;
    }
}