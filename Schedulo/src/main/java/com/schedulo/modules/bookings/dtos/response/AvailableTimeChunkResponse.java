package com.schedulo.modules.bookings.dtos.response;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import lombok.Data;

@Data
public class AvailableTimeChunkResponse {
    private DaysOfTheWeek day;
    private int startMinute;
    private int endMinute;
}