package com.foodbridgebackend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String senderEmail;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:${app.mail.from:}}") String senderEmail
    ) {
        this.mailSender = mailSender;
        this.senderEmail = senderEmail;
    }

    @Async("taskExecutor")
    public void sendResetEmail(String to, String resetLink) {
        if (senderEmail == null || senderEmail.isBlank()) {
            log.warn("Mail sender address not configured; skipping reset email for {}", to);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(to);
        message.setSubject("Reset your FoodBridge password");
        message.setText(
                "Click this link to reset your password:\n\n"
                        + resetLink
                        + "\n\nThe link expires in 15 minutes."
        );

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("Failed to send reset email to {}", to, ex);
        }
    }
}