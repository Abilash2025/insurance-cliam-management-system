package com.icms.notification.controller;

import com.icms.notification.dto.response.NotificationResponse;
import com.icms.notification.enums.NotificationStatus;
import com.icms.notification.enums.NotificationType;
import com.icms.notification.exception.GlobalExceptionHandler;
import com.icms.notification.exception.NotificationNotFoundException;
import com.icms.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(NotificationController.class)
@ActiveProfiles("test")
@Import(GlobalExceptionHandler.class)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @Test
    void shouldGetNotificationById() throws Exception {

        NotificationResponse response =
                createResponse();

        when(notificationService.getNotificationById(1L))
                .thenReturn(response);

        mockMvc.perform(
                        get("/api/notifications/1")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(
                        jsonPath("$.data.id").value(1)
                )
                .andExpect(
                        jsonPath("$.data.eventId")
                                .value("event-123")
                )
                .andExpect(
                        jsonPath("$.data.customerId")
                                .value(10)
                )
                .andExpect(
                        jsonPath("$.data.customerNumber")
                                .value("CUS-000010")
                )
                .andExpect(
                        jsonPath("$.data.recipientEmail")
                                .value("john@example.com")
                )
                .andExpect(
                        jsonPath("$.data.subject")
                                .value("Claim approved")
                )
                .andExpect(
                        jsonPath("$.data.status")
                                .value("SENT")
                );

        verify(notificationService)
                .getNotificationById(1L);
    }

    @Test
    void shouldReturnNotFoundWhenNotificationDoesNotExist()
            throws Exception {

        when(notificationService.getNotificationById(999L))
                .thenThrow(
                        new NotificationNotFoundException(
                                "Notification not found with id: 999"
                        )
                );

        mockMvc.perform(
                        get("/api/notifications/999")
                )
                .andExpect(status().isNotFound())
                .andExpect(
                        jsonPath("$.status").value(404)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("Not Found")
                );

        verify(notificationService)
                .getNotificationById(999L);
    }

    @Test
    void shouldGetAllNotifications() throws Exception {

        NotificationResponse response =
                createResponse();

        when(notificationService.getAllNotifications())
                .thenReturn(List.of(response));

        mockMvc.perform(
                        get("/api/notifications")
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.data.length()").value(1)
                )
                .andExpect(
                        jsonPath("$.data[0].id").value(1)
                )
                .andExpect(
                        jsonPath("$.data[0].customerId")
                                .value(10)
                );

        verify(notificationService)
                .getAllNotifications();
    }

    @Test
    void shouldGetNotificationsByCustomerId()
            throws Exception {

        NotificationResponse response =
                createResponse();

        when(
                notificationService
                        .getNotificationsByCustomerId(10L)
        ).thenReturn(List.of(response));

        mockMvc.perform(
                        get(
                                "/api/notifications/customer/10"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.data.length()")
                                .value(1)
                )
                .andExpect(
                        jsonPath("$.data[0].customerId")
                                .value(10)
                );

        verify(notificationService)
                .getNotificationsByCustomerId(10L);
    }

    private NotificationResponse createResponse() {

        return new NotificationResponse(
                1L,
                "event-123",
                NotificationType.CLAIM_APPROVED,
                10L,
                "CUS-000010",
                "john@example.com",
                "Claim approved",
                "Your claim has been approved.",
                NotificationStatus.SENT,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }
}