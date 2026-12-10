package com.schedulo.modules.notification.services;

import com.schedulo.modules.notification.data.enums.NotificationChannel;

public interface NotificationSender {
    NotificationChannel channel();

    void send(String recipient, String message, String idempotencyKey);
}
