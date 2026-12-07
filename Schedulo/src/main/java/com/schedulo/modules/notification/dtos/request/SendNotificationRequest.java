package com.schedulo.modules.notification.dtos.request;

import com.schedulo.modules.notification.data.enums.NotificationChannel;
import com.schedulo.modules.notification.data.models.Params;
import lombok.Data;


@Data
public class SendNotificationRequest {
    private String userId;
    private NotificationChannel channel;
    private Params params;
}
