package com.schedulo.modules.notification.services;

import com.schedulo.modules.notification.dtos.request.SendNotificationRequest;
import com.schedulo.modules.notification.dtos.response.SendNotificationResponse;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl implements NotificationService {
    @Override
    public SendNotificationResponse sendNotification(SendNotificationRequest request) {
        return null;
    }
}
