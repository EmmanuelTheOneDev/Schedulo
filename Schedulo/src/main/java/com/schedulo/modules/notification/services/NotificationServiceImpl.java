package com.schedulo.modules.notification.services;

import com.schedulo.common.exceptions.InvalidNotificationRequestException;
import com.schedulo.common.exceptions.NotificationDeliveryException;
import com.schedulo.common.exceptions.UserNotFoundException;
import com.schedulo.common.utils.NotificationMappers;
import com.schedulo.modules.auth.data.models.User;
import com.schedulo.modules.auth.data.repositories.UserRepository;
import com.schedulo.modules.bookings.events.BookingCreatedEvent;
import com.schedulo.modules.notification.data.enums.NotificationChannel;
import com.schedulo.modules.notification.data.enums.NotificationDeliveryStatus;
import com.schedulo.modules.notification.data.enums.NotificationPriority;
import com.schedulo.modules.notification.data.models.Notification;
import com.schedulo.modules.notification.data.repository.NotificationRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final List<NotificationSender> notificationSenders;

    public NotificationServiceImpl(UserRepository userRepository,
                                   NotificationRepository notificationRepository,
                                   List<NotificationSender> notificationSenders) {
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.notificationSenders = notificationSenders;
    }

    @Override
    public void sendBookingNotification(BookingCreatedEvent event) {
        if (event == null || event.bookingId() == null || event.bookingId().isBlank()
                || event.providerUserId() == null || event.providerUserId().isBlank()) {
            throw new InvalidNotificationRequestException("Booking event and provider owner id are required");
        }

        User providerOwner = userRepository.findById(event.providerUserId())
                .orElseThrow(() -> new UserNotFoundException(
                        "Provider owner " + event.providerUserId() + " does not exist"));
        // CHANGED: message text is built by NotificationMappers.
        String message = NotificationMappers.mapAppointmentMessage(event);
        List<RuntimeException> deliveryFailures = new ArrayList<>();

        for (NotificationSender sender : notificationSenders) {
            deliverChannel(event, providerOwner, message, sender, deliveryFailures);
        }

        if (!deliveryFailures.isEmpty()) {
            throw new NotificationDeliveryException("One or more booking notification channels failed",
                    deliveryFailures.getFirst());
        }
    }

    private void deliverChannel(BookingCreatedEvent event, User providerOwner, String message,
                                NotificationSender sender, List<RuntimeException> deliveryFailures) {
        NotificationChannel channel = sender.channel();
        String notificationId = event.bookingId() + "-" + channel.name();
        Notification notification = notificationRepository.findById(notificationId)
                // CHANGED: notification entity construction moved to NotificationMappers.
                .orElseGet(() -> NotificationMappers.mapNewNotification(notificationId, event.bookingId(),
                        channel, new Date()));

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
        // CHANGED: channel-specific params construction moved to NotificationMappers.
        notification.setParams(NotificationMappers.mapParams(channel, recipient, message));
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

    private String recipientFor(User providerOwner, NotificationChannel channel) {
        return switch (channel) {
            case EMAIL -> providerOwner.getEmail();
            case WHATSAPP -> providerOwner.getPhoneNumber();
        };
    }
}
