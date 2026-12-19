package com.schedulo.modules.bookings.dtos.response;

import lombok.Data;

@Data
public class BookMeetingResponse {
    private String bookingId;
    private AllocatedTimeResponse allocatedTime;
    private String serviceName;
    private String providerName;
    // ADDED: provider owner's phone number so the frontend can offer a "Notify on WhatsApp"
    // (wa.me) button right after a booking. Null when the provider has no phone on file.
    private String providerPhoneNumber;
}
