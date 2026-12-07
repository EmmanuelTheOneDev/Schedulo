package com.schedulo.modules.bookings.services;

import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.bookings.data.models.Booking;
import com.schedulo.modules.bookings.data.repository.BookingRepository;
import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests the durable booking-to-Kafka boundary without requiring a live broker. */
@ExtendWith(MockitoExtension.class)
class BookingEventPublisherTest {
    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private KafkaTemplate<String, BookingCreatedEvent> kafkaTemplate;

    private BookingEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new BookingEventPublisher(bookingRepository, kafkaTemplate, "booking-created");
    }

    @Test
    void publishPendingBookings_marksOutboxOnlyAfterKafkaAcknowledges() {
        Booking booking = confirmedBooking();
        CompletableFuture<SendResult<String, BookingCreatedEvent>> sendResult = new CompletableFuture<>();
        when(bookingRepository.findTop100ByStatusAndNotificationRequestedTrueAndNotificationEventPublishedFalseOrderByIdAsc(
                BookingStatus.CONFIRMED)).thenReturn(List.of(booking));
        when(kafkaTemplate.send(eq("booking-created"), eq(booking.getBookingId()), any(BookingCreatedEvent.class)))
                .thenReturn(sendResult);

        publisher.publishPendingBookings();

        assertFalse(booking.isNotificationEventPublished());
        ArgumentCaptor<BookingCreatedEvent> eventCaptor = ArgumentCaptor.forClass(BookingCreatedEvent.class);
        verify(kafkaTemplate).send(eq("booking-created"), eq(booking.getBookingId()), eventCaptor.capture());
        assertEquals("booking-123", eventCaptor.getValue().eventId());
        assertEquals("Jordan Lee", eventCaptor.getValue().customerName());
        assertEquals("Initial consultation", eventCaptor.getValue().description());
        verify(bookingRepository, never()).save(booking);

        sendResult.complete(null);

        assertTrue(booking.isNotificationEventPublished());
        verify(bookingRepository).save(booking);
    }

    @Test
    void publishPendingBookings_keepsOutboxPendingWhenKafkaSendFails() {
        Booking booking = confirmedBooking();
        CompletableFuture<SendResult<String, BookingCreatedEvent>> failedSend = new CompletableFuture<>();
        CompletableFuture<SendResult<String, BookingCreatedEvent>> retriedSend = new CompletableFuture<>();
        when(bookingRepository.findTop100ByStatusAndNotificationRequestedTrueAndNotificationEventPublishedFalseOrderByIdAsc(
                BookingStatus.CONFIRMED)).thenReturn(List.of(booking));
        when(kafkaTemplate.send(eq("booking-created"), eq(booking.getBookingId()), any(BookingCreatedEvent.class)))
                .thenReturn(failedSend, retriedSend);

        publisher.publishPendingBookings();
        failedSend.completeExceptionally(new IllegalStateException("Kafka unavailable"));

        assertFalse(booking.isNotificationEventPublished());
        verify(bookingRepository, never()).save(booking);

        publisher.publishPendingBookings();
        retriedSend.complete(null);

        assertTrue(booking.isNotificationEventPublished());
        verify(kafkaTemplate, times(2)).send(
                eq("booking-created"), eq(booking.getBookingId()), any(BookingCreatedEvent.class));
        verify(bookingRepository).save(booking);
    }

    private Booking confirmedBooking() {
        Booking booking = new Booking();
        booking.setBookingId("booking-123");
        booking.setSlug("provider-slug");
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCustomerName("Jordan Lee");
        booking.setDescription("Initial consultation");
        booking.setProviderUserId("provider-user-123");
        booking.setProviderName("Provider Name");
        booking.setServiceName("Consultation");
        booking.setTimeZone("UTC");
        booking.setNotificationRequested(true);
        return booking;
    }
}