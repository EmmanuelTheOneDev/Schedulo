package com.schedulo.modules.notification.services;

import com.schedulo.modules.bookings.events.BookingCreatedEvent;

public interface NotificationService {
    void sendBookingNotification(BookingCreatedEvent event);
}
