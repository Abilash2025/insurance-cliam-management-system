package com.icms.notification.service;

import com.icms.notification.dto.response.NotificationResponse;
import com.icms.notification.entity.Notification;
import com.icms.notification.exception.NotificationNotFoundException;
import com.icms.notification.mapper.NotificationMapper;
import com.icms.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            NotificationMapper notificationMapper
    ) {
        this.notificationRepository = notificationRepository;
        this.notificationMapper = notificationMapper;
    }

    @Override
    public NotificationResponse getNotificationById(Long id) {

        Notification notification = notificationRepository
                .findById(id)
                .orElseThrow(() ->
                        new NotificationNotFoundException(
                                "Notification not found with id: " + id
                        )
                );

        return notificationMapper.toResponse(notification);
    }

    @Override
    public List<NotificationResponse> getAllNotifications() {

        return notificationRepository.findAll()
                .stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Override
    public List<NotificationResponse> getNotificationsByCustomerId(
            Long customerId
    ) {

        return notificationRepository
                .findByCustomerId(customerId)
                .stream()
                .map(notificationMapper::toResponse)
                .toList();
    }
}