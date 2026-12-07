package com.schedulo.modules.notification.services;

import com.schedulo.modules.notification.data.enums.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Sends provider booking confirmations using the configured SMTP relay. */
@Component
@ConditionalOnProperty(prefix = "notification.delivery", name = "external-enabled",
        havingValue = "true", matchIfMissing = true)
public class EmailSender implements NotificationSender {
    private final JavaMailSender mailSender;
    private final String fromAddress;

    /** Creates the SMTP adapter with the application's configured sender address. */
    public EmailSender(JavaMailSender mailSender,
                       @Value("${notification.email.from:}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    /** Identifies this adapter as the email channel. */
    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    /** Sends the human-readable appointment confirmation to the provider owner's email address. */
    @Override
    public void send(String recipient, String message, String idempotencyKey) {
        if (fromAddress == null || fromAddress.isBlank() || recipient == null || recipient.isBlank()) {
            throw new IllegalStateException("A configured sender and recipient email address are required");
        }

        SimpleMailMessage mailMessage = new SimpleMailMessage();
        mailMessage.setFrom(fromAddress);
        mailMessage.setTo(recipient);
        mailMessage.setSubject("New appointment booking");
        mailMessage.setText(message);
        mailSender.send(mailMessage);
    }
}
