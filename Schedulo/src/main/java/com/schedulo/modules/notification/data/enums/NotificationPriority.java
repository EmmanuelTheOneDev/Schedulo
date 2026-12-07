package com.schedulo.modules.notification.data.enums;

import lombok.Getter;

@Getter
public enum NotificationPriority {
    HIGH(10),
    MEDIUM(5),
    LOW(1);

    private final int level;

    NotificationPriority(int level) {
        this.level = level;
    }
}
