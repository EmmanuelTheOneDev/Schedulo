package com.schedulo.modules.bookings.services;

import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.notification.services.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.stereotype.Component;

/** Consumes confirmed booking events and retries notification failures independently of the booking API. */
@Component
@ConditionalOnProperty(name = "schedulo.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class BookingCreatedEventListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(BookingCreatedEventListener.class);

    private final NotificationService notificationService;

    /** Provides the notification worker with the service that handles independent channel delivery. */
    public BookingCreatedEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** Hands each Kafka event to the idempotent notification service; thrown failures enter retry topics. */
    @RetryableTopic(
            attempts = "${schedulo.kafka.consumer-attempts:5}",
            backOff = @BackOff(delay = 1000, multiplier = 2.0),
            dltTopicSuffix = ".DLT")
    @KafkaListener(
            topics = "${schedulo.kafka.booking-created-topic:booking-created}",
            groupId = "${schedulo.kafka.notification-group-id:schedulo-notifications}")
    public void receive(BookingCreatedEvent event) {
        notificationService.sendBookingNotification(event);
    }

    /** Records exhausted events in application logs after Spring Kafka routes them to the DLT. */
    @DltHandler
    public void handleDeadLetter(BookingCreatedEvent event) {
        LOGGER.error("Booking notification retries were exhausted for event {}", event.eventId());
    }
}