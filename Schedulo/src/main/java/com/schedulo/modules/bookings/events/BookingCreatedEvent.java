package com.schedulo.modules.bookings.events;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;

public record BookingCreatedEvent(
        String eventId,
        String bookingId,
        String providerUserId,
        String providerName,
        String serviceName,
        String customerName,
        String description,
        DaysOfTheWeek day,
        int startMinute,
        int endMinute,
        String timeZone) {
}