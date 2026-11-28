package com.icms.email.service;

import com.icms.email.exception.InvalidEmailException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final String fromEmail;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String fromEmail
    ) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
    }

    @Override
    public void sendEmail(
            String recipientEmail,
            String subject,
            String message
    ) {

        if (recipientEmail == null
                || recipientEmail.isBlank()) {

            throw new InvalidEmailException(
                    "Recipient email cannot be empty"
            );
        }

        if (subject == null || subject.isBlank()) {

            throw new InvalidEmailException(
                    "Email subject cannot be empty"
            );
        }

        if (message == null || message.isBlank()) {

            throw new InvalidEmailException(
                    "Email message cannot be empty"
            );
        }

        SimpleMailMessage email =
                new SimpleMailMessage();

        email.setFrom(fromEmail);
        email.setTo(recipientEmail);
        email.setSubject(subject);
        email.setText(message);

        mailSender.send(email);
    }
}