package com.icms.notification.service;

import com.icms.notification.dto.response.NotificationResponse;

import java.util.List;

public interface NotificationService {

    NotificationResponse getNotificationById(Long id);

    List<NotificationResponse> getAllNotifications();

    List<NotificationResponse> getNotificationsByCustomerId(
            Long customerId
    );
}