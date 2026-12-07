package com.schedulo.modules.bookings.data.models;

import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document
@CompoundIndexes({
        @CompoundIndex(
                name = "unique_confirmed_booking_slot",
                def = "{'slug': 1, 'day': 1, 'startMinute': 1, 'endMinute': 1, 'status': 1}",
                unique = true),
        @CompoundIndex(name = "unique_booking_id", def = "{'bookingId': 1}", unique = true)
})
public class Booking {
    @Id
    private String id;
    private String slug;
    private String bookingId;
    private BookingStatus status;
    private DaysOfTheWeek day;
    private int startMinute;
    private int endMinute;
    private String customerName;
    private String description;
    private String providerUserId;
    private String providerName;
    private String serviceName;
    private String timeZone;
    private boolean notificationRequested;
    private boolean notificationEventPublished;
}
