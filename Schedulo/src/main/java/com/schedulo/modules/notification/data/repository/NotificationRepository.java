package com.schedulo.modules.notification.data.repository;

import com.schedulo.modules.notification.data.models.Notification;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {
}
