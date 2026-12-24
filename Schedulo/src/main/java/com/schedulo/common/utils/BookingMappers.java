package com.schedulo.common.utils;

import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.bookings.data.models.Booking;
import com.schedulo.modules.bookings.dtos.requests.BookMeetingRequest;
import com.schedulo.modules.bookings.dtos.response.AllocatedTimeResponse;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import com.schedulo.modules.bookings.dtos.response.BookMeetingResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
import com.schedulo.modules.bookings.dtos.response.ProviderBookingResponse;
import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.Provider;

import java.util.List;
import java.util.UUID;

public class BookingMappers {

    public static AvailableTimeChunkResponse mapChunk(BookMeetingRequest request){
        AvailableTimeChunkResponse chunkResponse = new AvailableTimeChunkResponse();
        chunkResponse.setDay(request.getDay());
        chunkResponse.setStartMinute(request.getStartMinute());
        chunkResponse.setEndMinute(request.getEndMinute());
        return chunkResponse;
    }

    // ADDED: creates one available chunk response (used by the availability calculation).
    public static AvailableTimeChunkResponse mapAvailableTimeChunk(DaysOfTheWeek day, int startMinute, int endMinute) {
        AvailableTimeChunkResponse chunkResponse = new AvailableTimeChunkResponse();
        chunkResponse.setDay(day);
        chunkResponse.setStartMinute(startMinute);
        chunkResponse.setEndMinute(endMinute);
        return chunkResponse;
    }

    // ADDED: availability response mapping moved out of BookingServiceImpl.
    public static CheckAvailabilityResponse mapAvailabilityResponse(List<AvailableTimeChunkResponse> availableTimeChunks) {
        CheckAvailabilityResponse response = new CheckAvailabilityResponse();
        response.setAvailableTimeChunks(availableTimeChunks);
        return response;
    }

    public static Booking mapBooking(Provider provider, BookMeetingRequest request){
        Booking booking = new Booking();
        // A confirmed booking keeps the provider and booker snapshots needed by the outbox relay.
        booking.setSlug(provider.getSlug());
        booking.setBookingId(provider.getSlug() + "-" + UUID.randomUUID());
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setDay(request.getDay());
        booking.setStartMinute(request.getStartMinute());
        booking.setEndMinute(request.getEndMinute());
        booking.setCustomerName(request.getName());
        booking.setDescription(request.getDescription());
        booking.setProviderUserId(provider.getUserId());
        booking.setProviderName(provider.getBusinessName());
        booking.setServiceName(provider.getServiceName());
        booking.setTimeZone(provider.getTimeZone());
        booking.setNotificationRequested(true);
        return  booking;
    }

    public static BookMeetingResponse mapResponse(Booking booking, Provider provider){
        return mapResponse(booking, provider, null);
    }

    // ADDED: overload that also carries the provider owner's phone number for the frontend
    // WhatsApp notify button. The original two-argument method is kept (delegating with null)
    // so existing callers and tests are unaffected.
    public static BookMeetingResponse mapResponse(Booking booking, Provider provider, String providerPhoneNumber){
        BookMeetingResponse response = new BookMeetingResponse();
        response.setBookingId(booking.getBookingId());
        AllocatedTimeResponse allocatedTime = new AllocatedTimeResponse();
        allocatedTime.setStartMinute(booking.getStartMinute());
        allocatedTime.setEndMinute(booking.getEndMinute());
        response.setAllocatedTime(allocatedTime);
        response.setServiceName(provider.getServiceName());
        response.setProviderName(provider.getBusinessName());
        response.setProviderPhoneNumber(providerPhoneNumber);
        return response;
    }

    // ADDED: dashboard booking mapping moved out of BookingServiceImpl.
    public static ProviderBookingResponse mapProviderBooking(Booking booking) {
        ProviderBookingResponse response = new ProviderBookingResponse();
        response.setBookingId(booking.getBookingId());
        response.setDay(booking.getDay());
        response.setStartMinute(booking.getStartMinute());
        response.setEndMinute(booking.getEndMinute());
        response.setCustomerName(booking.getCustomerName());
        response.setDescription(booking.getDescription());
        response.setServiceName(booking.getServiceName());
        response.setStatus(booking.getStatus());
        return response;
    }

    // ADDED: booking-to-event mapping moved out of BookingEventPublisher.
    public static BookingCreatedEvent mapBookingCreatedEvent(Booking booking) {
        return new BookingCreatedEvent(
                booking.getBookingId(),
                booking.getBookingId(),
                booking.getProviderUserId(),
                booking.getProviderName(),
                booking.getServiceName(),
                booking.getCustomerName(),
                booking.getDescription(),
                booking.getDay(),
                booking.getStartMinute(),
                booking.getEndMinute(),
                booking.getTimeZone());
    }
}
