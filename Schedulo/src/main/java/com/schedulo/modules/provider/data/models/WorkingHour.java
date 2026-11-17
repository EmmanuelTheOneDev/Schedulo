package com.schedulo.modules.provider.data.models;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WorkingHour {
    DaysOfTheWeek daysOfTheWeek;
    LocalDateTime startTime;
    LocalDateTime endTime;
    LocalDateTime breakStart;
    LocalDateTime breakEnd;
}
