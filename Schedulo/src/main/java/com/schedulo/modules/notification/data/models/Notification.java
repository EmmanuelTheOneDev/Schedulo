package com.schedulo.modules.notification.data.models;

import com.schedulo.modules.notification.data.enums.NotificationChannel;
import com.schedulo.modules.notification.data.enums.NotificationDeliveryStatus;
import com.schedulo.modules.notification.data.enums.NotificationPriority;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@Document
@CompoundIndex(name = "unique_booking_channel_notification", def = "{'bookingId': 1, 'channel': 1}", unique = true)
public class Notification {
    // The deterministic Mongo id prevents a booking/channel pair from being created twice.
    @Id
    private String id;
    private String userId;
    private String bookingId;
    private NotificationChannel channel;
    private NotificationPriority priority;
    private Params params;
    // Existing status remains a simple delivered flag for API compatibility.
    private boolean status;
    private Date  createdAt;
    private Date updatedAt;
    // Delivery state, recipient, and retry metadata let duplicate events skip completed channels.
    private NotificationDeliveryStatus deliveryStatus;
    private String recipient;
    private String message;
    private int attempts;
    private String lastError;
    private Date sentAt;
}
