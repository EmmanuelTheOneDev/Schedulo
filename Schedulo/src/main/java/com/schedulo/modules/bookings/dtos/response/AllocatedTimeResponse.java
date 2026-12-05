package com.schedulo.modules.bookings.dtos.response;

import lombok.Data;

@Data
public class AllocatedTimeResponse {
    private int startMinute;
    private int endMinute;
}