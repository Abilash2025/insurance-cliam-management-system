package com.icms.email.service;

public interface EmailService {

	void sendEmail(
            String recipientEmail,
            String subject,
            String message
    );
	
}
