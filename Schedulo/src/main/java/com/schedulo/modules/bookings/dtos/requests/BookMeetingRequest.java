package com.schedulo.modules.bookings.dtos.requests;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import lombok.Data;

@Data
public class BookMeetingRequest {
    private String slug;
    private DaysOfTheWeek day;
    private int startMinute;
    private int endMinute;
}
