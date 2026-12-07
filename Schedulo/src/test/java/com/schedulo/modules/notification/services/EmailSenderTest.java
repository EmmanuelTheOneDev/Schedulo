package com.schedulo.modules.notification.services;

import com.schedulo.modules.notification.data.enums.NotificationChannel;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** Tests the SMTP adapter's externally visible message fields without connecting to a mail server. */
class EmailSenderTest {

    @Test
    void send_deliversToTheRequestedProviderAddress() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailSender sender = new EmailSender(mailSender, "notifications@example.com");

        sender.send("provider@example.com", "Appointment details", "booking-1-EMAIL");

        org.mockito.ArgumentCaptor<SimpleMailMessage> messageCaptor =
                org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        assertEquals("notifications@example.com", messageCaptor.getValue().getFrom());
        assertEquals("provider@example.com", messageCaptor.getValue().getTo()[0]);
        assertEquals("New appointment booking", messageCaptor.getValue().getSubject());
        assertEquals("Appointment details", messageCaptor.getValue().getText());
        assertEquals(NotificationChannel.EMAIL, sender.channel());
    }

    @Test
    void send_rejectsMissingFromAddressBeforeUsingSmtp() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailSender sender = new EmailSender(mailSender, " ");

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> sender.send("provider@example.com", "Appointment details", "booking-1-EMAIL"));

        org.mockito.Mockito.verifyNoInteractions(mailSender);
    }
}