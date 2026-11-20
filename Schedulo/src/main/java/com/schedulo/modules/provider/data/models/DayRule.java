package com.schedulo.modules.provider.data.models;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import lombok.Data;

@Data
public class DayRule {
    private DaysOfTheWeek day;
    private boolean isOpen;
    private int rangeStartMinute;
    private int rangeEndMinute;
}
