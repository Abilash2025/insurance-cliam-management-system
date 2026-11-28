package com.icms.notification.service;

import com.icms.notification.dto.response.NotificationResponse;
import com.icms.notification.entity.Notification;
import com.icms.notification.exception.NotificationNotFoundException;
import com.icms.notification.mapper.NotificationMapper;
import com.icms.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationMapper notificationMapper;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @Test
    void shouldReturnNotificationById() {

        Notification notification = new Notification();
        notification.setId(1L);

        NotificationResponse response =
                new NotificationResponse(
                        1L,
                        "event-123",
                        null,
                        10L,
                        "CUS-000010",
                        "john@example.com",
                        "Claim approved",
                        "Your claim has been approved.",
                        null,
                        null,
                        null
                );

        when(notificationRepository.findById(1L))
                .thenReturn(Optional.of(notification));

        when(notificationMapper.toResponse(notification))
                .thenReturn(response);

        NotificationResponse result =
                notificationService.getNotificationById(1L);

        assertEquals(response, result);

        verify(notificationRepository)
                .findById(1L);

        verify(notificationMapper)
                .toResponse(notification);
    }

    @Test
    void shouldThrowExceptionWhenNotificationNotFound() {

        when(notificationRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotificationNotFoundException.class,
                () -> notificationService.getNotificationById(999L)
        );

        verify(notificationRepository)
                .findById(999L);

        verifyNoInteractions(notificationMapper);
    }

    @Test
    void shouldReturnAllNotifications() {

        Notification notification1 = new Notification();
        notification1.setId(1L);

        Notification notification2 = new Notification();
        notification2.setId(2L);

        NotificationResponse response1 =
                mock(NotificationResponse.class);

        NotificationResponse response2 =
                mock(NotificationResponse.class);

        when(notificationRepository.findAll())
                .thenReturn(
                        List.of(
                                notification1,
                                notification2
                        )
                );

        when(notificationMapper.toResponse(notification1))
                .thenReturn(response1);

        when(notificationMapper.toResponse(notification2))
                .thenReturn(response2);

        List<NotificationResponse> result =
                notificationService.getAllNotifications();

        assertEquals(
                List.of(response1, response2),
                result
        );

        verify(notificationRepository)
                .findAll();

        verify(notificationMapper)
                .toResponse(notification1);

        verify(notificationMapper)
                .toResponse(notification2);
    }

    @Test
    void shouldReturnNotificationsForCustomer() {

        Notification notification1 = new Notification();
        notification1.setId(1L);

        Notification notification2 = new Notification();
        notification2.setId(2L);

        NotificationResponse response1 =
                mock(NotificationResponse.class);

        NotificationResponse response2 =
                mock(NotificationResponse.class);

        when(notificationRepository.findByCustomerId(10L))
                .thenReturn(
                        List.of(
                                notification1,
                                notification2
                        )
                );

        when(notificationMapper.toResponse(notification1))
                .thenReturn(response1);

        when(notificationMapper.toResponse(notification2))
                .thenReturn(response2);

        List<NotificationResponse> result =
                notificationService
                        .getNotificationsByCustomerId(10L);

        assertEquals(
                List.of(response1, response2),
                result
        );

        verify(notificationRepository)
                .findByCustomerId(10L);
    }
}