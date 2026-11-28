
package com.icms.notification.integration;

import com.icms.notification.entity.Notification;
import com.icms.notification.enums.NotificationStatus;
import com.icms.notification.enums.NotificationType;
import com.icms.notification.repository.NotificationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@ActiveProfiles("test")
class NotificationRepositoryIntegrationTest {

    @Autowired
    private NotificationRepository notificationRepository;

    private Notification notification;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();

        notification = new Notification();
        notification.setEventId(UUID.randomUUID().toString());
        notification.setType(NotificationType.CUSTOMER_CREATED);
        notification.setCustomerId(1L);
        notification.setCustomerNumber("CUS-000001");
        notification.setRecipientEmail("john@example.com");
        notification.setSubject("Welcome to ICMS");
        notification.setMessage("Your customer account has been created.");
        notification.setStatus(NotificationStatus.PENDING);
    }

    @Test
    void shouldSaveAndRetrieveNotificationById() {
        Notification saved = notificationRepository.saveAndFlush(notification);

        Optional<Notification> result =
                notificationRepository.findById(saved.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getEventId()).isEqualTo(notification.getEventId());
        assertThat(result.get().getCustomerId()).isEqualTo(1L);
        assertThat(result.get().getRecipientEmail())
                .isEqualTo("john@example.com");
    }

    @Test
    void shouldFindNotificationByEventId() {
        notificationRepository.saveAndFlush(notification);

        Optional<Notification> result =
                notificationRepository.findByEventId(notification.getEventId());

        assertThat(result).isPresent();
        assertThat(result.get().getType())
                .isEqualTo(NotificationType.CUSTOMER_CREATED);
    }

    @Test
    void shouldReturnTrueWhenEventIdExists() {
        notificationRepository.saveAndFlush(notification);

        assertThat(notificationRepository.existsByEventId(
                notification.getEventId()
        )).isTrue();
    }

    @Test
    void shouldReturnFalseWhenEventIdDoesNotExist() {
        assertThat(notificationRepository.existsByEventId(
                UUID.randomUUID().toString()
        )).isFalse();
    }

    @Test
    void shouldFindNotificationsByCustomerId() {
        notificationRepository.saveAndFlush(notification);

        Notification second = new Notification();
        second.setEventId(UUID.randomUUID().toString());
        second.setType(NotificationType.POLICY_CREATED);
        second.setCustomerId(1L);
        second.setCustomerNumber("CUS-000001");
        second.setRecipientEmail("john@example.com");
        second.setSubject("Policy created");
        second.setMessage("Your policy has been created.");
        second.setStatus(NotificationStatus.PENDING);

        notificationRepository.saveAndFlush(second);

        List<Notification> results =
                notificationRepository.findByCustomerId(1L);

        assertThat(results).hasSize(2);
        assertThat(results)
                .extracting(Notification::getCustomerId)
                .containsOnly(1L);
    }

    @Test
    void shouldRejectDuplicateEventId() {
        notificationRepository.saveAndFlush(notification);

        Notification duplicate = new Notification();
        duplicate.setEventId(notification.getEventId());
        duplicate.setType(NotificationType.CUSTOMER_UPDATED);
        duplicate.setCustomerId(2L);
        duplicate.setCustomerNumber("CUS-000002");
        duplicate.setRecipientEmail("jane@example.com");
        duplicate.setSubject("Customer updated");
        duplicate.setMessage("Your customer details have been updated.");
        duplicate.setStatus(NotificationStatus.PENDING);

        assertThrows(
                RuntimeException.class,
                () -> notificationRepository.saveAndFlush(duplicate)
        );
    }
}
