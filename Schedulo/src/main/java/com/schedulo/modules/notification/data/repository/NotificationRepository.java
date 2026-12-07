package com.schedulo.modules.notification.data.repository;

import com.schedulo.modules.notification.data.models.Notification;
import com.schedulo.modules.notification.data.enums.NotificationChannel;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    // Provides an explicit lookup seam for channel-level idempotency and retry processing.
    Optional<Notification> findByBookingIdAndChannel(String bookingId, NotificationChannel channel);
}
