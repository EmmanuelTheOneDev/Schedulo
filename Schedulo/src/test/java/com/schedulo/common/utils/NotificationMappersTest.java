package com.schedulo.common.utils;

import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.notification.data.enums.NotificationChannel;
import com.schedulo.modules.notification.data.enums.NotificationDeliveryStatus;
import com.schedulo.modules.notification.data.models.EmailParams;
import com.schedulo.modules.notification.data.models.Notification;
import com.schedulo.modules.notification.data.models.WhatsappParams;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for NotificationMappers - pure mapping, no Spring context. */
class NotificationMappersTest {

    private BookingCreatedEvent event(String serviceName, String timeZone) {
        return new BookingCreatedEvent("booking-1", "booking-1", "user-1", "Clay Clinic",
                serviceName, "Jordan Lee", "First visit", DaysOfTheWeek.MONDAY, 540, 570, timeZone);
    }

    @Test
    void mapNewNotification_createsPendingNotificationShell() {
        Date createdAt = new Date();

        Notification notification = NotificationMappers.mapNewNotification(
                "booking-1-EMAIL", "booking-1", NotificationChannel.EMAIL, createdAt);

        assertEquals("booking-1-EMAIL", notification.getId());
        assertEquals("booking-1", notification.getBookingId());
        assertEquals(NotificationChannel.EMAIL, notification.getChannel());
        assertEquals(createdAt, notification.getCreatedAt());
        assertEquals(NotificationDeliveryStatus.PENDING, notification.getDeliveryStatus());
    }

    @Test
    void mapParams_emailChannel_returnsEmailParams() {
        var params = NotificationMappers.mapParams(NotificationChannel.EMAIL, "p@example.com", "Hello");

        EmailParams emailParams = assertInstanceOf(EmailParams.class, params);
        assertEquals("p@example.com", emailParams.getEmail());
        assertEquals("Hello", emailParams.getMessage());
    }

    @Test
    void mapParams_whatsappChannel_returnsWhatsappParams() {
        var params = NotificationMappers.mapParams(NotificationChannel.WHATSAPP, "+2348012345678", "Hello");

        WhatsappParams whatsappParams = assertInstanceOf(WhatsappParams.class, params);
        assertEquals("+2348012345678", whatsappParams.getPhoneNumber());
        assertEquals("Hello", whatsappParams.getMessage());
    }

    @Test
    void mapEmailParams_andMapWhatsappParams_buildChannelModels() {
        EmailParams email = NotificationMappers.mapEmailParams("a@b.com", "msg");
        WhatsappParams whatsapp = NotificationMappers.mapWhatsappParams("2348000000000", "msg");

        assertEquals("a@b.com", email.getEmail());
        assertEquals("msg", email.getMessage());
        assertEquals("2348000000000", whatsapp.getPhoneNumber());
        assertEquals("msg", whatsapp.getMessage());
    }

    @Test
    void mapAppointmentMessage_includesServiceCustomerAndTimes() {
        String message = NotificationMappers.mapAppointmentMessage(event("Massage", "GMT+01:00"));

        assertEquals("You have a Massage appointment with Jordan Lee on MONDAY from 09:00 to 09:30 GMT+01:00. Details: First visit",
                message);
    }

    @Test
    void mapAppointmentMessage_usesGenericServiceAndSkipsBlankTimeZone() {
        String message = NotificationMappers.mapAppointmentMessage(event(" ", ""));

        assertEquals("You have an appointment with Jordan Lee on MONDAY from 09:00 to 09:30. Details: First visit",
                message);
    }

    @Test
    void mapAppointmentMessage_usesGenericServiceWhenNull() {
        String message = NotificationMappers.mapAppointmentMessage(event(null, null));

        assertTrue(message.startsWith("You have an appointment with Jordan Lee"));
    }

    @Test
    void timeAt_padsHoursAndMinutes() {
        assertEquals("00:00", NotificationMappers.timeAt(0));
        assertEquals("09:05", NotificationMappers.timeAt(545));
        assertEquals("23:59", NotificationMappers.timeAt(1439));
    }
}
