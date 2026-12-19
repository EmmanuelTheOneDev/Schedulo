package com.schedulo.modules.bookings.services;

import com.schedulo.modules.bookings.dtos.requests.BookMeetingRequest;
import com.schedulo.modules.bookings.dtos.requests.CheckAvailabilityRequest;
import com.schedulo.modules.bookings.dtos.response.BookMeetingResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;

public interface BookingService {

    CheckAvailabilityResponse checkAvailability(CheckAvailabilityRequest request);

    BookMeetingResponse bookMeeting(BookMeetingRequest request);

    // ADDED for the provider dashboard: the provider's confirmed appointments in week order.
    java.util.List<com.schedulo.modules.bookings.dtos.response.ProviderBookingResponse> getProviderBookings(String userId);
}
