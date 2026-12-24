package com.schedulo.common.utils;

import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.notification.data.enums.NotificationChannel;
import com.schedulo.modules.notification.data.enums.NotificationDeliveryStatus;
import com.schedulo.modules.notification.data.models.EmailParams;
import com.schedulo.modules.notification.data.models.Notification;
import com.schedulo.modules.notification.data.models.Params;
import com.schedulo.modules.notification.data.models.WhatsappParams;

import java.util.Date;

// ADDED: notification mapping helpers moved out of NotificationServiceImpl.
public class NotificationMappers {

    // Builds the persisted notification shell for a booking/channel pair.
    public static Notification mapNewNotification(String id, String bookingId, NotificationChannel channel,
                                                   Date createdAt) {
        Notification notification = new Notification();
        notification.setId(id);
        notification.setBookingId(bookingId);
        notification.setChannel(channel);
        notification.setCreatedAt(createdAt);
        notification.setDeliveryStatus(NotificationDeliveryStatus.PENDING);
        return notification;
    }

    // Stores the channel-specific request shape for inspection and later delivery audits.
    public static Params mapParams(NotificationChannel channel, String recipient, String message) {
        if (channel == NotificationChannel.EMAIL) {
            return mapEmailParams(recipient, message);
        }
        return mapWhatsappParams(recipient, message);
    }

    public static EmailParams mapEmailParams(String email, String message) {
        EmailParams params = new EmailParams();
        params.setEmail(email);
        params.setMessage(message);
        return params;
    }

    public static WhatsappParams mapWhatsappParams(String phoneNumber, String message) {
        WhatsappParams params = new WhatsappParams();
        params.setPhoneNumber(phoneNumber);
        params.setMessage(message);
        return params;
    }

    // Builds the human-readable appointment confirmation sent as the email/WhatsApp body.
    public static String mapAppointmentMessage(BookingCreatedEvent event) {
        String service = event.serviceName() == null || event.serviceName().isBlank()
                ? "an appointment" : "a " + event.serviceName() + " appointment";
        String timeZone = event.timeZone() == null || event.timeZone().isBlank() ? "" : " " + event.timeZone();
        return "You have " + service + " with " + event.customerName() + " on " + event.day()
                + " from " + timeAt(event.startMinute()) + " to " + timeAt(event.endMinute()) + timeZone
                + ". Details: " + event.description();
    }

    public static String timeAt(int minuteOfDay) {
        return "%02d:%02d".formatted(minuteOfDay / 60, minuteOfDay % 60);
    }
}
