package com.schedulo.common.utils;

import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.bookings.data.models.Booking;
import com.schedulo.modules.bookings.dtos.requests.BookMeetingRequest;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import com.schedulo.modules.bookings.dtos.response.BookMeetingResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
import com.schedulo.modules.bookings.dtos.response.ProviderBookingResponse;
import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.Provider;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for BookingMappers - pure mapping, no Spring context. */
class BookingMappersTest {

    private Provider provider() {
        Provider provider = new Provider();
        provider.setSlug("clay-clinic");
        provider.setUserId("user-1");
        provider.setBusinessName("Clay Clinic");
        provider.setServiceName("Massage");
        provider.setTimeZone("GMT+01:00");
        return provider;
    }

    private Booking booking() {
        Booking booking = new Booking();
        booking.setBookingId("clay-clinic-abc");
        booking.setSlug("clay-clinic");
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setDay(DaysOfTheWeek.MONDAY);
        booking.setStartMinute(540);
        booking.setEndMinute(570);
        booking.setCustomerName("Jordan Lee");
        booking.setDescription("First visit");
        booking.setProviderUserId("user-1");
        booking.setProviderName("Clay Clinic");
        booking.setServiceName("Massage");
        booking.setTimeZone("GMT+01:00");
        return booking;
    }

    @Test
    void mapChunk_copiesSelectedTimeFromRequest() {
        BookMeetingRequest request = new BookMeetingRequest();
        request.setDay(DaysOfTheWeek.TUESDAY);
        request.setStartMinute(600);
        request.setEndMinute(630);

        AvailableTimeChunkResponse chunk = BookingMappers.mapChunk(request);

        assertEquals(DaysOfTheWeek.TUESDAY, chunk.getDay());
        assertEquals(600, chunk.getStartMinute());
        assertEquals(630, chunk.getEndMinute());
    }

    @Test
    void mapAvailableTimeChunk_copiesArguments() {
        AvailableTimeChunkResponse chunk = BookingMappers.mapAvailableTimeChunk(DaysOfTheWeek.FRIDAY, 60, 90);

        assertEquals(DaysOfTheWeek.FRIDAY, chunk.getDay());
        assertEquals(60, chunk.getStartMinute());
        assertEquals(90, chunk.getEndMinute());
    }

    @Test
    void mapAvailabilityResponse_wrapsChunks() {
        List<AvailableTimeChunkResponse> chunks = new ArrayList<>();
        chunks.add(BookingMappers.mapAvailableTimeChunk(DaysOfTheWeek.MONDAY, 540, 570));

        CheckAvailabilityResponse response = BookingMappers.mapAvailabilityResponse(chunks);

        assertEquals(1, response.getAvailableTimeChunks().size());
        assertEquals(540, response.getAvailableTimeChunks().get(0).getStartMinute());
    }

    @Test
    void mapBooking_buildsConfirmedBookingWithProviderSnapshot() {
        BookMeetingRequest request = new BookMeetingRequest();
        request.setDay(DaysOfTheWeek.MONDAY);
        request.setStartMinute(540);
        request.setEndMinute(570);
        request.setName("Jordan Lee");
        request.setDescription("First visit");

        Booking booking = BookingMappers.mapBooking(provider(), request);

        assertTrue(booking.getBookingId().startsWith("clay-clinic-"));
        assertEquals("clay-clinic", booking.getSlug());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(DaysOfTheWeek.MONDAY, booking.getDay());
        assertEquals(540, booking.getStartMinute());
        assertEquals(570, booking.getEndMinute());
        assertEquals("Jordan Lee", booking.getCustomerName());
        assertEquals("First visit", booking.getDescription());
        assertEquals("user-1", booking.getProviderUserId());
        assertEquals("Clay Clinic", booking.getProviderName());
        assertEquals("Massage", booking.getServiceName());
        assertEquals("GMT+01:00", booking.getTimeZone());
        assertTrue(booking.isNotificationRequested());
    }

    @Test
    void mapResponse_withoutPhoneNumber_returnsBookingSummary() {
        BookMeetingResponse response = BookingMappers.mapResponse(booking(), provider());

        assertEquals("clay-clinic-abc", response.getBookingId());
        assertEquals(540, response.getAllocatedTime().getStartMinute());
        assertEquals(570, response.getAllocatedTime().getEndMinute());
        assertEquals("Massage", response.getServiceName());
        assertEquals("Clay Clinic", response.getProviderName());
        assertNull(response.getProviderPhoneNumber());
    }

    @Test
    void mapResponse_withPhoneNumber_carriesProviderPhone() {
        BookMeetingResponse response = BookingMappers.mapResponse(booking(), provider(), "+2348012345678");

        assertEquals("+2348012345678", response.getProviderPhoneNumber());
    }

    @Test
    void mapProviderBooking_copiesBookingFields() {
        ProviderBookingResponse response = BookingMappers.mapProviderBooking(booking());

        assertEquals("clay-clinic-abc", response.getBookingId());
        assertEquals(DaysOfTheWeek.MONDAY, response.getDay());
        assertEquals(540, response.getStartMinute());
        assertEquals(570, response.getEndMinute());
        assertEquals("Jordan Lee", response.getCustomerName());
        assertEquals("First visit", response.getDescription());
        assertEquals("Massage", response.getServiceName());
        assertEquals(BookingStatus.CONFIRMED, response.getStatus());
    }

    @Test
    void mapBookingCreatedEvent_copiesBookingIntoEvent() {
        BookingCreatedEvent event = BookingMappers.mapBookingCreatedEvent(booking());

        assertEquals("clay-clinic-abc", event.eventId());
        assertEquals("clay-clinic-abc", event.bookingId());
        assertEquals("user-1", event.providerUserId());
        assertEquals("Clay Clinic", event.providerName());
        assertEquals("Massage", event.serviceName());
        assertEquals("Jordan Lee", event.customerName());
        assertEquals("First visit", event.description());
        assertEquals(DaysOfTheWeek.MONDAY, event.day());
        assertEquals(540, event.startMinute());
        assertEquals(570, event.endMinute());
        assertEquals("GMT+01:00", event.timeZone());
    }
}
