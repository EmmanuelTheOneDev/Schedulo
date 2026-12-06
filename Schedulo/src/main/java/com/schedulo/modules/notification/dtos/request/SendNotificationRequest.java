package com.schedulo.modules.notification.dtos.request;

import com.schedulo.modules.notification.data.models.Channels;
import com.schedulo.modules.notification.data.models.Params;
import lombok.Data;


@Data
public class SendNotificationRequest {
    private String userId;
    private Channels channel;
    private Params params;
}
