package com.schedulo.modules.ai.ports;

import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;

/** Port for real provider availability, implemented in-process by the bookings module. */
public interface AvailabilityProvider {
    CheckAvailabilityResponse getAvailability(String slug);
}
