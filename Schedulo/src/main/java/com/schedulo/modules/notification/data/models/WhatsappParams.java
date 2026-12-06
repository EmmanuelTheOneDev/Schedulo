package com.schedulo.modules.notification.data.models;

import lombok.Data;

@Data
public class WhatsappParams extends  Params {
    private String phoneNumber;
    private String message;
}
