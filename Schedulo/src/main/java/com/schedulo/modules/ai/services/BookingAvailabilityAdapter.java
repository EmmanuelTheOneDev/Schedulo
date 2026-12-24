package com.schedulo.modules.ai.services;

import com.schedulo.modules.ai.ports.AvailabilityProvider;
import com.schedulo.modules.bookings.dtos.requests.CheckAvailabilityRequest;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
import com.schedulo.modules.bookings.services.BookingService;
import org.springframework.stereotype.Component;

/** In-process adapter: the AI module reads real availability through the bookings service. */
@Component
public class BookingAvailabilityAdapter implements AvailabilityProvider {
    private final BookingService bookingService;

    public BookingAvailabilityAdapter(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Override
    public CheckAvailabilityResponse getAvailability(String slug) {
        CheckAvailabilityRequest request = new CheckAvailabilityRequest();
        request.setSlug(slug);
        return bookingService.checkAvailability(request);
    }
}
