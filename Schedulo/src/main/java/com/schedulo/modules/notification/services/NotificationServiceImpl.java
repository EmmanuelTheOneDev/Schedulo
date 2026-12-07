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
import com.schedulo.modules.notification.data.models.Params;
import com.schedulo.modules.notification.data.models.WhatsappParams;
import com.schedulo.modules.notification.data.repository.NotificationRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Resolves the provider owner and tracks email/WhatsApp results independently for each booking. */
@Service
public class NotificationServiceImpl implements NotificationService {
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final List<NotificationSender> notificationSenders;

    /** Injects the database and external delivery adapters used by the asynchronous worker. */
    public NotificationServiceImpl(UserRepository userRepository,
                                   NotificationRepository notificationRepository,
                                   List<NotificationSender> notificationSenders) {
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.notificationSenders = notificationSenders;
    }

    @Override
    public void sendBookingNotification(BookingCreatedEvent event) {
        // Kafka events are keyed by booking id, and channel state prevents duplicate confirmations on redelivery.
        if (event == null || event.bookingId() == null || event.bookingId().isBlank()
                || event.providerUserId() == null || event.providerUserId().isBlank()) {
            throw new InvalidNotificationRequestException("Booking event and provider owner id are required");
        }

        User providerOwner = userRepository.findById(event.providerUserId())
                .orElseThrow(() -> new UserNotFoundException(
                        "Provider owner " + event.providerUserId() + " does not exist"));
        String message = appointmentMessage(event);
        List<RuntimeException> deliveryFailures = new ArrayList<>();

        for (NotificationSender sender : notificationSenders) {
            deliverChannel(event, providerOwner, message, sender, deliveryFailures);
        }

        // Throw only after attempting every channel so a temporary failure on one does not block the other.
        if (!deliveryFailures.isEmpty()) {
            throw new NotificationDeliveryException("One or more booking notification channels failed",
                    deliveryFailures.getFirst());
        }
    }

    /** Persists pending state before network delivery and records each channel outcome for safe retries. */
    private void deliverChannel(BookingCreatedEvent event, User providerOwner, String message,
                                NotificationSender sender, List<RuntimeException> deliveryFailures) {
        NotificationChannel channel = sender.channel();
        String notificationId = event.bookingId() + "-" + channel.name();
        Notification notification = notificationRepository.findById(notificationId)
                .orElseGet(() -> newNotification(notificationId, event, channel));

        if (notification.isStatus() || notification.getDeliveryStatus() == NotificationDeliveryStatus.SENT) {
            return;
        }

        String recipient = recipientFor(providerOwner, channel);
        Date now = new Date();
        notification.setUserId(providerOwner.getId());
        notification.setBookingId(event.bookingId());
        notification.setChannel(channel);
        notification.setRecipient(recipient);
        notification.setMessage(message);
        notification.setParams(paramsFor(channel, recipient, message));
        notification.setPriority(NotificationPriority.HIGH);
        notification.setDeliveryStatus(NotificationDeliveryStatus.PENDING);
        notification.setUpdatedAt(now);

        // Saving before calling an external service makes retry state durable if delivery fails.
        try {
            notificationRepository.save(notification);
        } catch (DuplicateKeyException exception) {
            Notification concurrentlyCreated = notificationRepository.findByBookingIdAndChannel(
                    event.bookingId(), channel).orElseThrow(() -> exception);
            if (concurrentlyCreated.isStatus()
                    || concurrentlyCreated.getDeliveryStatus() == NotificationDeliveryStatus.SENT) {
                return;
            }
            notification = concurrentlyCreated;
        }

        try {
            sender.send(recipient, message, notificationId);
            notification.setStatus(true);
            notification.setDeliveryStatus(NotificationDeliveryStatus.SENT);
            notification.setSentAt(new Date());
            notification.setLastError(null);
        } catch (RuntimeException exception) {
            notification.setStatus(false);
            notification.setDeliveryStatus(NotificationDeliveryStatus.PENDING);
            notification.setLastError(exception.getMessage());
            deliveryFailures.add(exception);
        }

        notification.setAttempts(notification.getAttempts() + 1);
        notification.setUpdatedAt(new Date());
        notificationRepository.save(notification);
    }

    /** Creates the deterministic Mongo document used to deduplicate one booking/channel pair. */
    private Notification newNotification(String id, BookingCreatedEvent event, NotificationChannel channel) {
        Notification notification = new Notification();
        notification.setId(id);
        notification.setBookingId(event.bookingId());
        notification.setChannel(channel);
        notification.setCreatedAt(new Date());
        notification.setDeliveryStatus(NotificationDeliveryStatus.PENDING);
        return notification;
    }

    /** Uses the matching contact detail from the provider owner's account for each channel. */
    private String recipientFor(User providerOwner, NotificationChannel channel) {
        return switch (channel) {
            case EMAIL -> providerOwner.getEmail();
            case WHATSAPP -> providerOwner.getPhoneNumber();
        };
    }

    /** Stores the channel-specific request shape for inspection and later delivery audits. */
    private Params paramsFor(NotificationChannel channel, String recipient, String message) {
        if (channel == NotificationChannel.EMAIL) {
            EmailParams params = new EmailParams();
            params.setEmail(recipient);
            params.setMessage(message);
            return params;
        }

        WhatsappParams params = new WhatsappParams();
        params.setPhoneNumber(recipient);
        params.setMessage(message);
        return params;
    }

    /** Builds the human-readable appointment confirmation from the immutable event snapshot. */
    private String appointmentMessage(BookingCreatedEvent event) {
        String service = event.serviceName() == null || event.serviceName().isBlank()
                ? "an appointment" : "a " + event.serviceName() + " appointment";
        String timeZone = event.timeZone() == null || event.timeZone().isBlank() ? "" : " " + event.timeZone();
        return "You have " + service + " with " + event.customerName() + " on " + event.day()
                + " from " + timeAt(event.startMinute()) + " to " + timeAt(event.endMinute()) + timeZone
                + ". Details: " + event.description();
    }

    /** Formats a minute-of-day value for appointment messages. */
    private String timeAt(int minuteOfDay) {
        return "%02d:%02d".formatted(minuteOfDay / 60, minuteOfDay % 60);
    }
}
