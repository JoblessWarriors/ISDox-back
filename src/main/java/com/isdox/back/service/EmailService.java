package com.isdox.back.service;

import com.isdox.back.event.UserCreatedEvent;
import com.isdox.back.exception.EmailDeliveryException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@Slf4j
public class EmailService {

    public static final String TASK_EXECUTOR = "taskExecutor";
    public static final String WELCOME_EMAIL_SUBJECT = "Welcome to ISDox - Your Temporary Password";
    public static final String WELCOME_EMAIL_BODY_TEMPLATE = """
            Welcome to the ISDox Document Management System!
            
            Your account has been successfully created. Please use the following temporary password to log in:
            
            %s
            
            We strongly recommend that you change your password upon your first login.
            
            Best regards,
            The ISDox Team""";

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public EmailService(@SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection") JavaMailSender mailSender,
                        @Value("${app.mail.from-address}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @Async(TASK_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleUserCreatedEvent(UserCreatedEvent event) {
        String to = event.email();
        String temporaryPassword = event.generatedPassword();
        log.info("Sending welcome email asynchronously to {}", to);
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(WELCOME_EMAIL_SUBJECT);
            message.setText(String.format(WELCOME_EMAIL_BODY_TEMPLATE, temporaryPassword));

            mailSender.send(message);
            log.info("Successfully sent welcome email to {}", to);
        } catch (Exception e) {
            log.error("Failed to send welcome email to {}", to, e);
            throw new EmailDeliveryException("Failed to send welcome email to " + to, e);
        }
    }

    @Async(TASK_EXECUTOR)
    public void sendDossierResponseEmail(String to, String subject, String body, byte[] attachmentBytes, String attachmentName) {
        log.info("Sending dossier response email asynchronously to {}", to);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body);
            
            helper.addAttachment(attachmentName, new ByteArrayResource(attachmentBytes));
            
            mailSender.send(message);
            log.info("Successfully sent dossier response email to {}", to);
        } catch (Exception e) {
            log.error("Failed to send dossier response email to {}", to, e);
            throw new EmailDeliveryException("Failed to send dossier response email to " + to, e);
        }
    }
}
