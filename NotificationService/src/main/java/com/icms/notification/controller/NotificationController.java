package com.icms.notification.controller;

import com.icms.notification.dto.response.ApiResponse;
import com.icms.notification.dto.response.NotificationResponse;
import com.icms.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<NotificationResponse>>
    getNotificationById(@PathVariable Long id) {

        NotificationResponse response =
                notificationService.getNotificationById(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Notification retrieved successfully",
                        response
                )
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationResponse>>>
    getAllNotifications() {

        List<NotificationResponse> response =
                notificationService.getAllNotifications();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Notifications retrieved successfully",
                        response
                )
        );
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>>
    getNotificationsByCustomerId(
            @PathVariable Long customerId
    ) {

        List<NotificationResponse> response =
                notificationService
                        .getNotificationsByCustomerId(customerId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customer notifications retrieved successfully",
                        response
                )
        );
    }
}