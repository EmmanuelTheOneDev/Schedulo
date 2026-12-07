package com.schedulo.modules.notification.services;

import com.schedulo.modules.bookings.events.BookingCreatedEvent;

/** Defines the booking-event notification operation used by the Kafka consumer. */
public interface NotificationService {
    /** Delivers the confirmed booking event to each configured provider-owner channel. */
    void sendBookingNotification(BookingCreatedEvent event);
}
