package com.schedulo.modules.notification.data.models;

import com.schedulo.modules.notification.data.enums.Channels;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@Document
public class Notification {
    @Id
    private String id;
    private String userId;
    private Channels channel;
    private Params params;
    private boolean status;
    private Date  createdAt;
    private Date updatedAt;
}
