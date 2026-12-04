package com.schedulo.modules.bookings.services;

import com.schedulo.modules.bookings.dtos.requests.BookMeetingRequest;
import com.schedulo.modules.bookings.dtos.requests.CheckAvailabilityRequest;
import com.schedulo.modules.bookings.dtos.response.BookMeetingResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;

public interface BookingService {

    CheckAvailabilityResponse checkAvailability(CheckAvailabilityRequest request);

    BookMeetingResponse bookMeeting(BookMeetingRequest request);
}
