package com.schedulo.modules.bookings.services;

import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.notification.services.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.annotation.RetryableTopic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/** Tests that the Kafka worker delegates deliveries and exposes failures to Spring's retry policy. */
class BookingCreatedEventListenerTest {
    private NotificationService notificationService;
    private BookingCreatedEventListener listener;

    @BeforeEach
    void setUp() {
        notificationService = mock(NotificationService.class);
        listener = new BookingCreatedEventListener(notificationService);
    }

    @Test
    void receive_passesTheBookingEventToNotificationDelivery() {
        BookingCreatedEvent event = new BookingCreatedEvent("booking-1", "booking-1", "owner-1",
                "Provider", "Consultation", "Jordan Lee", "Initial consultation",
                null, 540, 570, "UTC");

        listener.receive(event);

        verify(notificationService).sendBookingNotification(event);
    }

    @Test
    void receive_propagatesDeliveryFailuresForKafkaRetry() throws NoSuchMethodException {
        BookingCreatedEvent event = new BookingCreatedEvent("booking-1", "booking-1", "owner-1",
                "Provider", "Consultation", "Jordan Lee", "Initial consultation",
                null, 540, 570, "UTC");
        doThrow(new IllegalStateException("SMTP unavailable"))
                .when(notificationService).sendBookingNotification(event);

        assertThrows(IllegalStateException.class, () -> listener.receive(event));
        RetryableTopic retryPolicy = BookingCreatedEventListener.class
                .getMethod("receive", BookingCreatedEvent.class).getAnnotation(RetryableTopic.class);
        assertEquals("${schedulo.kafka.consumer-attempts:5}", retryPolicy.attempts());
        assertEquals(".DLT", retryPolicy.dltTopicSuffix());
    }
}