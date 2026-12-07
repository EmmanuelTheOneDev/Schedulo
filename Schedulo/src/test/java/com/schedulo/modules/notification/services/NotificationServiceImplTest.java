package com.schedulo.modules.notification.services;

import com.schedulo.common.exceptions.InvalidNotificationRequestException;
import com.schedulo.common.exceptions.NotificationDeliveryException;
import com.schedulo.common.exceptions.UserNotFoundException;
import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.notification.data.enums.NotificationChannel;
import com.schedulo.modules.notification.data.enums.NotificationDeliveryStatus;
import com.schedulo.modules.notification.data.enums.NotificationPriority;
import com.schedulo.modules.notification.data.models.EmailParams;
import com.schedulo.modules.notification.data.models.Notification;
import com.schedulo.modules.notification.data.models.WhatsappParams;
import com.schedulo.modules.notification.data.repository.NotificationRepository;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests provider notification routing, persisted delivery state, and duplicate-event handling. */
@SpringBootTest(properties = "notification.delivery.external-enabled=false")
@Import(NotificationServiceImplTest.NotificationSenderTestConfiguration.class)
class NotificationServiceImplTest {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationServiceImpl notificationService;

    @Autowired
    @Qualifier("emailTestSender")
    private RecordingNotificationSender emailSender;

    @Autowired
    @Qualifier("whatsappTestSender")
    private RecordingNotificationSender whatsappSender;

    private String providerUserId;
    private String bookingId;

    @BeforeEach
    void setUp() {
        providerUserId = "notification-test-user-" + UUID.randomUUID();
        bookingId = "notification-test-booking-" + UUID.randomUUID();
        emailSender.reset();
        whatsappSender.reset();
        userRepository.save(providerOwner());
    }

    @AfterEach
    void cleanUp() {
        notificationRepository.findAll().stream()
                .filter(notification -> bookingId.equals(notification.getBookingId()))
                .forEach(notificationRepository::delete);
        userRepository.deleteById(providerUserId);
    }

    @Test
    void sendBookingNotification_sendsAppointmentDetailsToBothProviderContacts() {
        String message = expectedMessage();

        notificationService.sendBookingNotification(bookingEvent());

        assertEquals(List.of(new Delivery("provider@example.com", message, bookingId + "-EMAIL")),
                emailSender.deliveries());
        assertEquals(List.of(new Delivery("+15551234567", message, bookingId + "-WHATSAPP")),
                whatsappSender.deliveries());
        assertPersistedNotification(bookingId + "-EMAIL", NotificationChannel.EMAIL,
                "provider@example.com", message, NotificationDeliveryStatus.SENT, 1, null);
        assertPersistedNotification(bookingId + "-WHATSAPP", NotificationChannel.WHATSAPP,
                "+15551234567", message, NotificationDeliveryStatus.SENT, 1, null);
    }

    @Test
    void sendBookingNotification_skipsChannelsAlreadySentForDuplicateKafkaEvent() {
        notificationService.sendBookingNotification(bookingEvent());
        emailSender.clearDeliveries();
        whatsappSender.clearDeliveries();

        notificationService.sendBookingNotification(bookingEvent());

        assertTrue(emailSender.deliveries().isEmpty());
        assertTrue(whatsappSender.deliveries().isEmpty());
    }

    @Test
    void sendBookingNotification_retriesOnlyTheChannelThatPreviouslyFailed() {
        emailSender.failNextDelivery("SMTP is temporarily unavailable");

        assertThrows(NotificationDeliveryException.class,
                () -> notificationService.sendBookingNotification(bookingEvent()));
        assertPersistedNotification(bookingId + "-EMAIL", NotificationChannel.EMAIL,
                "provider@example.com", expectedMessage(), NotificationDeliveryStatus.PENDING, 1,
                "SMTP is temporarily unavailable");
        assertPersistedNotification(bookingId + "-WHATSAPP", NotificationChannel.WHATSAPP,
                "+15551234567", expectedMessage(), NotificationDeliveryStatus.SENT, 1, null);

        notificationService.sendBookingNotification(bookingEvent());

        assertEquals(2, emailSender.deliveries().size());
        assertEquals(1, whatsappSender.deliveries().size());
        assertPersistedNotification(bookingId + "-EMAIL", NotificationChannel.EMAIL,
                "provider@example.com", expectedMessage(), NotificationDeliveryStatus.SENT, 2, null);
        assertPersistedNotification(bookingId + "-WHATSAPP", NotificationChannel.WHATSAPP,
                "+15551234567", expectedMessage(), NotificationDeliveryStatus.SENT, 1, null);
    }

    @Test
    void sendBookingNotification_attemptsOtherChannelsAndPersistsFailedDelivery() {
        emailSender.failNextDelivery("SMTP is temporarily unavailable");

        assertThrows(NotificationDeliveryException.class,
                () -> notificationService.sendBookingNotification(bookingEvent()));

        assertEquals(List.of(new Delivery("provider@example.com", expectedMessage(), bookingId + "-EMAIL")),
                emailSender.deliveries());
        assertEquals(List.of(new Delivery("+15551234567", expectedMessage(), bookingId + "-WHATSAPP")),
                whatsappSender.deliveries());
        assertPersistedNotification(bookingId + "-EMAIL", NotificationChannel.EMAIL,
                "provider@example.com", expectedMessage(), NotificationDeliveryStatus.PENDING, 1,
                "SMTP is temporarily unavailable");
        assertPersistedNotification(bookingId + "-WHATSAPP", NotificationChannel.WHATSAPP,
                "+15551234567", expectedMessage(), NotificationDeliveryStatus.SENT, 1, null);
    }

    @Test
    void sendBookingNotification_throwsUserNotFoundExceptionWhenProviderOwnerDoesNotExist() {
        userRepository.deleteById(providerUserId);

        assertThrows(UserNotFoundException.class,
                () -> notificationService.sendBookingNotification(bookingEvent()));
    }

    @Test
    void sendBookingNotification_rejectsNullEventWithCustomException() {
        assertThrows(InvalidNotificationRequestException.class,
                () -> notificationService.sendBookingNotification(null));
    }

    private void assertPersistedNotification(String id, NotificationChannel channel, String recipient,
                                            String message, NotificationDeliveryStatus deliveryStatus,
                                            int attempts, String lastError) {
        Notification notification = notificationRepository.findById(id).orElseThrow();
        assertEquals(id, notification.getId());
        assertEquals(providerUserId, notification.getUserId());
        assertEquals(bookingId, notification.getBookingId());
        assertEquals(channel, notification.getChannel());
        assertEquals(NotificationPriority.HIGH, notification.getPriority());
        assertEquals(deliveryStatus, notification.getDeliveryStatus());
        assertEquals(recipient, notification.getRecipient());
        assertEquals(message, notification.getMessage());
        assertEquals(attempts, notification.getAttempts());
        assertEquals(lastError, notification.getLastError());
        assertNotNull(notification.getCreatedAt());
        assertNotNull(notification.getUpdatedAt());
        if (deliveryStatus == NotificationDeliveryStatus.SENT) {
            assertTrue(notification.isStatus());
            assertNotNull(notification.getSentAt());
        } else {
            assertFalse(notification.isStatus());
            assertNull(notification.getSentAt());
        }

        if (channel == NotificationChannel.EMAIL) {
            EmailParams params = assertInstanceOf(EmailParams.class, notification.getParams());
            assertEquals(recipient, params.getEmail());
            assertEquals(message, params.getMessage());
        } else {
            WhatsappParams params = assertInstanceOf(WhatsappParams.class, notification.getParams());
            assertEquals(recipient, params.getPhoneNumber());
            assertEquals(message, params.getMessage());
        }
    }

    private User providerOwner() {
        User user = new User();
        user.setId(providerUserId);
        user.setEmail("provider@example.com");
        user.setPhoneNumber("+15551234567");
        return user;
    }

    private BookingCreatedEvent bookingEvent() {
        return new BookingCreatedEvent(bookingId, bookingId, providerUserId, "Provider Name",
                "Consultation", "Jordan Lee", "Initial consultation", DaysOfTheWeek.MONDAY,
                540, 570, "UTC");
    }

    private String expectedMessage() {
        return "You have a Consultation appointment with Jordan Lee on MONDAY from 09:00 to 09:30 UTC. "
                + "Details: Initial consultation";
    }

    @TestConfiguration
    static class NotificationSenderTestConfiguration {
        @Bean
        RecordingNotificationSender emailTestSender() {
            return new RecordingNotificationSender(NotificationChannel.EMAIL);
        }

        @Bean
        RecordingNotificationSender whatsappTestSender() {
            return new RecordingNotificationSender(NotificationChannel.WHATSAPP);
        }
    }

    private static class RecordingNotificationSender implements NotificationSender {
        private final NotificationChannel channel;
        private final List<Delivery> deliveries = new ArrayList<>();
        private String nextFailure;

        private RecordingNotificationSender(NotificationChannel channel) {
            this.channel = channel;
        }

        @Override
        public NotificationChannel channel() {
            return channel;
        }

        @Override
        public void send(String recipient, String message, String idempotencyKey) {
            deliveries.add(new Delivery(recipient, message, idempotencyKey));
            if (nextFailure != null) {
                String failure = nextFailure;
                nextFailure = null;
                throw new IllegalStateException(failure);
            }
        }

        private void failNextDelivery(String message) {
            nextFailure = message;
        }

        private void reset() {
            deliveries.clear();
            nextFailure = null;
        }

        private void clearDeliveries() {
            deliveries.clear();
        }

        private List<Delivery> deliveries() {
            return List.copyOf(deliveries);
        }
    }

    private record Delivery(String recipient, String message, String idempotencyKey) {
    }
}