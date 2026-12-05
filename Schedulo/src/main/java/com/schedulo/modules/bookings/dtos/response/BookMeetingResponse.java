package com.schedulo.modules.bookings.dtos.response;

import lombok.Data;

@Data
public class BookMeetingResponse {
    private String bookingId;
    private AllocatedTimeResponse allocatedTime;
    private String serviceName;
    private String providerName;
}
