package com.schedulo.modules.bookings.services;

import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.bookings.data.models.Booking;
import com.schedulo.modules.bookings.data.repository.BookingRepository;
import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Relays persisted confirmed bookings to Kafka and leaves failed sends available for another poll. */
@Component
@ConditionalOnProperty(name = "schedulo.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class BookingEventPublisher {
    private static final Logger LOGGER = LoggerFactory.getLogger(BookingEventPublisher.class);

    private final BookingRepository bookingRepository;
    private final KafkaTemplate<String, BookingCreatedEvent> kafkaTemplate;
    private final String bookingCreatedTopic;

    /** Creates the scheduled relay using the booking store as its durable outbox. */
    public BookingEventPublisher(BookingRepository bookingRepository,
                                 KafkaTemplate<String, BookingCreatedEvent> kafkaTemplate,
                                 @Value("${schedulo.kafka.booking-created-topic:booking-created}") String bookingCreatedTopic) {
        this.bookingRepository = bookingRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.bookingCreatedTopic = bookingCreatedTopic;
    }

    /** Publishes only confirmed booking documents, so no event can precede a successful MongoDB save. */
    @Scheduled(fixedDelayString = "${schedulo.kafka.outbox.poll-interval-ms:1000}")
    public void publishPendingBookings() {
        bookingRepository.findTop100ByStatusAndNotificationRequestedTrueAndNotificationEventPublishedFalseOrderByIdAsc(
                        BookingStatus.CONFIRMED)
                .forEach(this::publish);
    }

    /** Marks the outbox row only after Kafka acknowledges; an unsuccessful send remains eligible for retry. */
    private void publish(Booking booking) {
        BookingCreatedEvent event = new BookingCreatedEvent(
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

        try {
            kafkaTemplate.send(bookingCreatedTopic, event.eventId(), event)
                    .whenComplete((result, failure) -> {
                        if (failure != null) {
                            LOGGER.warn("Could not publish booking event {}; it will be retried", event.eventId(), failure);
                            return;
                        }

                        booking.setNotificationEventPublished(true);
                        try {
                            bookingRepository.save(booking);
                        } catch (RuntimeException exception) {
                            LOGGER.warn("Could not mark booking event {} as published; it may be published again",
                                    event.eventId(), exception);
                        }
                    });
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not start publishing booking event {}; it will be retried", event.eventId(), exception);
        }
    }
}