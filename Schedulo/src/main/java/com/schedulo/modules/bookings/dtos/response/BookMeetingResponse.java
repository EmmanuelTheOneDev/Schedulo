package com.schedulo.modules.bookings.dtos.response;

import lombok.Data;

@Data
public class BookMeetingResponse {
    private String bookingId;
    private int allocatedTime;
    private String serviceName;
    private String providerName;
}
