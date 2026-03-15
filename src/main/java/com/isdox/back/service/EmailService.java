package com.isdox.back.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Async("taskExecutor")
    public void sendWelcomeEmail(String to, String temporaryPassword) {
        log.info("Sending welcome email asynchronously to {}", to);
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject("Welcome to ISDox - Your Temporary Password");
            message.setText("Welcome to the ISDox Document Management System!\n\n" +
                    "Your account has been successfully created. Please use the following temporary password to log in:\n\n" +
                    temporaryPassword + "\n\n" +
                    "You will be required to change your password upon your first login.\n\n" +
                    "Best regards,\nThe ISDox Team");

            mailSender.send(message);
            log.info("Successfully sent welcome email to {}", to);
        } catch (Exception e) {
            log.error("Failed to send welcome email to {}: {}", to, e.getMessage());
        }
    }
}
