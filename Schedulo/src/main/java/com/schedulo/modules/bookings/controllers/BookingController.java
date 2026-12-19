package com.schedulo.modules.bookings.controllers;

import com.schedulo.common.utils.ApiResponse;
import com.schedulo.modules.bookings.dtos.requests.BookMeetingRequest;
import com.schedulo.modules.bookings.dtos.requests.CheckAvailabilityRequest;
import com.schedulo.modules.bookings.dtos.response.BookMeetingResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
import com.schedulo.modules.bookings.services.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/booking")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/availability")
    public ResponseEntity<ApiResponse> checkAvailability(@Valid @RequestBody CheckAvailabilityRequest request) {
        CheckAvailabilityResponse response = bookingService.checkAvailability(request);
        return ResponseEntity.status(HttpStatus.OK).body(new ApiResponse(true, response));
    }

    @PostMapping("/book-meeting")
    public ResponseEntity<ApiResponse> bookMeeting(@Valid @RequestBody BookMeetingRequest request) {
        BookMeetingResponse response = bookingService.bookMeeting(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse(true, response));
    }

    // ADDED for the provider dashboard: list a provider's confirmed appointments.
    // The path variable is named explicitly because the build does not use the -parameters flag.
    @GetMapping("/provider/{userId}")
    public ResponseEntity<ApiResponse> getProviderBookings(@PathVariable("userId") String userId) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ApiResponse(true, bookingService.getProviderBookings(userId)));
    }
}
