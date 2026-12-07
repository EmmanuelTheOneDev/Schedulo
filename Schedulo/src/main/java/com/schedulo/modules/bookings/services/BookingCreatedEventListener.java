package com.schedulo.modules.bookings.services;

import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.notification.services.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.stereotype.Component;

/** Consumes confirmed booking events and retries notification failures independently of the booking API. */
@Slf4j
@Component
@ConditionalOnProperty(name = "schedulo.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class BookingCreatedEventListener {

    private final NotificationService notificationService;

    public BookingCreatedEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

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
        log.error("Booking notification retries were exhausted for event {}", event.eventId());
    }
}