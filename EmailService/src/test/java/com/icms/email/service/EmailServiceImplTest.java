package com.icms.email.service;

import com.icms.email.exception.InvalidEmailException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailServiceImpl emailService;

    @Test
    void shouldSendEmail() {

        emailService.sendEmail(
                "john@example.com",
                "Claim approved",
                "Your claim has been approved."
        );

        ArgumentCaptor<SimpleMailMessage>
                captor =
                ArgumentCaptor.forClass(
                        SimpleMailMessage.class
                );

        verify(mailSender)
                .send(captor.capture());

        SimpleMailMessage message =
                captor.getValue();

        assertArrayEquals(
                new String[]{"john@example.com"},
                message.getTo()
        );

        assertEquals(
                "Claim approved",
                message.getSubject()
        );

        assertEquals(
                "Your claim has been approved.",
                message.getText()
        );
    }

    @Test
    void shouldRejectEmptyRecipientEmail() {

        assertThrows(
                InvalidEmailException.class,
                () -> emailService.sendEmail(
                        "",
                        "Claim approved",
                        "Your claim has been approved."
                )
        );

        verifyNoInteractions(mailSender);
    }

    @Test
    void shouldRejectNullRecipientEmail() {

        assertThrows(
                InvalidEmailException.class,
                () -> emailService.sendEmail(
                        null,
                        "Claim approved",
                        "Your claim has been approved."
                )
        );

        verifyNoInteractions(mailSender);
    }

    @Test
    void shouldRejectEmptySubject() {

        assertThrows(
                InvalidEmailException.class,
                () -> emailService.sendEmail(
                        "john@example.com",
                        "",
                        "Your claim has been approved."
                )
        );

        verifyNoInteractions(mailSender);
    }

    @Test
    void shouldRejectEmptyMessage() {

        assertThrows(
                InvalidEmailException.class,
                () -> emailService.sendEmail(
                        "john@example.com",
                        "Claim approved",
                        ""
                )
        );

        verifyNoInteractions(mailSender);
    }

    @Test
    void shouldPropagateMailSendingFailure() {

        doThrow(
                new RuntimeException("SMTP server unavailable")
        )
        .when(mailSender)
        .send(any(SimpleMailMessage.class));

        RuntimeException exception =
                assertThrows(
                        RuntimeException.class,
                        () -> emailService.sendEmail(
                                "john@example.com",
                                "Claim approved",
                                "Your claim has been approved."
                        )
                );

        assertEquals(
                "SMTP server unavailable",
                exception.getMessage()
        );
    }
}