package com.schedulo.modules.bookings.dtos.response;

import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import lombok.Data;

// ADDED for the provider dashboard: a compact view of one confirmed appointment.
@Data
public class ProviderBookingResponse {
    private String bookingId;
    private DaysOfTheWeek day;
    private int startMinute;
    private int endMinute;
    private String customerName;
    private String description;
    private String serviceName;
    private BookingStatus status;
}
