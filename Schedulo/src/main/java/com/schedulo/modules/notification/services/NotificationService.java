package com.schedulo.modules.notification.services;

import com.schedulo.modules.notification.dtos.request.SendNotificationRequest;
import com.schedulo.modules.notification.dtos.response.SendNotificationResponse;

public interface NotificationService {

    SendNotificationResponse sendNotification(SendNotificationRequest request);
}
