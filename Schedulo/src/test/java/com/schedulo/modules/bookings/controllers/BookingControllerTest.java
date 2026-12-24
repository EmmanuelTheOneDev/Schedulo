package com.schedulo.modules.bookings.controllers;

import com.schedulo.common.exceptions.BookingTimeSlotAlreadyTakenException;
// ADDED for the provider bookings endpoint test.
import com.schedulo.common.exceptions.InvalidBookingRequestException;
import com.schedulo.common.exceptions.GlobalExceptionHandler;
import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.bookings.dtos.requests.BookMeetingRequest;
import com.schedulo.modules.bookings.dtos.requests.CheckAvailabilityRequest;
import com.schedulo.modules.bookings.dtos.response.AllocatedTimeResponse;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import com.schedulo.modules.bookings.dtos.response.BookMeetingResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
import com.schedulo.modules.bookings.dtos.response.ProviderBookingResponse;
import com.schedulo.modules.bookings.services.BookingService;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
// ADDED for the provider bookings endpoint test.
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class BookingControllerTest {
    private BookingService bookingService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        bookingService = mock(BookingService.class);
        mockMvc = standaloneSetup(new BookingController(bookingService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @SneakyThrows
    void testThatInvalidAvailabilityRequest_returnsBadRequest() {
        mockMvc.perform(post("/api/booking/availability")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(bookingService);
    }

    @Test
    @SneakyThrows
    void testThatValidAvailabilityRequest_returnsOk() {
        AvailableTimeChunkResponse chunk = new AvailableTimeChunkResponse();
        chunk.setDay(DaysOfTheWeek.MONDAY);
        chunk.setStartMinute(540);
        chunk.setEndMinute(570);
        CheckAvailabilityResponse response = new CheckAvailabilityResponse();
        response.setAvailableTimeChunks(List.of(chunk));
        when(bookingService.checkAvailability(any(CheckAvailabilityRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/booking/availability")
                        .contentType("application/json")
                        .content("""
                                {"slug":"lagos-wellness"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.availableTimeChunks[0].day").value("MONDAY"))
                .andExpect(jsonPath("$.data.availableTimeChunks[0].startMinute").value(540))
                .andExpect(jsonPath("$.data.availableTimeChunks[0].endMinute").value(570));

        ArgumentCaptor<CheckAvailabilityRequest> requestCaptor = ArgumentCaptor.forClass(CheckAvailabilityRequest.class);
        verify(bookingService).checkAvailability(requestCaptor.capture());
        assertEquals("lagos-wellness", requestCaptor.getValue().getSlug());
    }

    @Test
    @SneakyThrows
    void testThatInvalidBookMeetingRequest_returnsBadRequest() {
        mockMvc.perform(post("/api/booking/book-meeting")
                        .contentType("application/json")
                        .content("""
                                {"slug":"lagos-wellness","startMinute":540,"endMinute":570}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(bookingService);
    }

    @Test
    @SneakyThrows
    void testThatBookMeetingWithoutName_returnsBadRequest() {
        mockMvc.perform(post("/api/booking/book-meeting")
                        .contentType("application/json")
                        .content("""
                                {"slug":"lagos-wellness","day":"MONDAY","startMinute":540,
                                 "endMinute":570,"description":"Initial consultation"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    @SneakyThrows
    void testThatBookMeetingWithoutDescription_returnsBadRequest() {
        mockMvc.perform(post("/api/booking/book-meeting")
                        .contentType("application/json")
                        .content("""
                                {"slug":"lagos-wellness","day":"MONDAY","startMinute":540,
                                 "endMinute":570,"name":"Jordan Lee"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    @SneakyThrows
    void testThatValidBookMeetingRequest_returnsCreated() {
        BookMeetingResponse response = new BookMeetingResponse();
        response.setBookingId("lagos-wellness-booking-123");
        AllocatedTimeResponse allocatedTime = new AllocatedTimeResponse();
        allocatedTime.setStartMinute(540);
        allocatedTime.setEndMinute(570);
        response.setAllocatedTime(allocatedTime);
        response.setServiceName("Massage");
        response.setProviderName("Lagos Wellness");
        when(bookingService.bookMeeting(any(BookMeetingRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/booking/book-meeting")
                        .contentType("application/json")
                        .content("""
                                {
                                  "slug":"lagos-wellness",
                                  "day":"MONDAY",
                                  "startMinute":540,
                                  "endMinute":570,
                                  "name":"Jordan Lee",
                                  "description":"Initial consultation"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.bookingId").value("lagos-wellness-booking-123"))
                .andExpect(jsonPath("$.data.allocatedTime.startMinute").value(540))
                .andExpect(jsonPath("$.data.allocatedTime.endMinute").value(570))
                .andExpect(jsonPath("$.data.serviceName").value("Massage"))
                .andExpect(jsonPath("$.data.providerName").value("Lagos Wellness"));

        ArgumentCaptor<BookMeetingRequest> requestCaptor = ArgumentCaptor.forClass(BookMeetingRequest.class);
        verify(bookingService).bookMeeting(requestCaptor.capture());
        assertEquals("lagos-wellness", requestCaptor.getValue().getSlug());
        assertEquals(DaysOfTheWeek.MONDAY, requestCaptor.getValue().getDay());
        assertEquals(540, requestCaptor.getValue().getStartMinute());
        assertEquals(570, requestCaptor.getValue().getEndMinute());
        assertEquals("Jordan Lee", requestCaptor.getValue().getName());
        assertEquals("Initial consultation", requestCaptor.getValue().getDescription());
    }

    @Test
    @SneakyThrows
    void testThatAlreadyBookedSlot_returnsConflict() {
        when(bookingService.bookMeeting(any(BookMeetingRequest.class)))
                .thenThrow(new BookingTimeSlotAlreadyTakenException("Time slot is already taken"));

        mockMvc.perform(post("/api/booking/book-meeting")
                        .contentType("application/json")
                        .content("""
                                {
                                  "slug":"lagos-wellness",
                                  "day":"MONDAY",
                                  "startMinute":540,
                                  "endMinute":570,
                                  "name":"Jordan Lee",
                                  "description":"Initial consultation"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.data").value("Time slot is already taken"));
    }

    // ADDED: GET /api/booking/provider/{userId} returns the provider's confirmed bookings.
    @Test
    @SneakyThrows
    void testThatProviderBookings_returnsOk() {
        ProviderBookingResponse booking = new ProviderBookingResponse();
        booking.setBookingId("lagos-wellness-booking-1");
        booking.setDay(DaysOfTheWeek.MONDAY);
        booking.setStartMinute(540);
        booking.setEndMinute(570);
        booking.setCustomerName("Jordan Lee");
        booking.setDescription("Initial consultation");
        booking.setServiceName("Massage");
        booking.setStatus(BookingStatus.CONFIRMED);
        when(bookingService.getProviderBookings("user-123")).thenReturn(List.of(booking));

        mockMvc.perform(get("/api/booking/provider/user-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data[0].bookingId").value("lagos-wellness-booking-1"))
                .andExpect(jsonPath("$.data[0].day").value("MONDAY"))
                .andExpect(jsonPath("$.data[0].startMinute").value(540))
                .andExpect(jsonPath("$.data[0].customerName").value("Jordan Lee"));

        verify(bookingService).getProviderBookings("user-123");
    }

    // ADDED: an invalid provider user id returns 400.
    @Test
    @SneakyThrows
    void testThatProviderBookingsWithInvalidUserId_returnsBadRequest() {
        when(bookingService.getProviderBookings("%20"))
                .thenThrow(new InvalidBookingRequestException("Provider user id is required"));

        mockMvc.perform(get("/api/booking/provider/%20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));
    }
}