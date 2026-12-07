package com.schedulo.modules.notification.services;

import com.schedulo.modules.notification.data.enums.NotificationChannel;

/** Defines the external transport contract shared by email and WhatsApp delivery adapters. */
public interface NotificationSender {
    /** Identifies the notification channel implemented by this sender. */
    NotificationChannel channel();

    /** Sends one message using the stable key associated with its booking and channel. */
    void send(String recipient, String message, String idempotencyKey);
}
