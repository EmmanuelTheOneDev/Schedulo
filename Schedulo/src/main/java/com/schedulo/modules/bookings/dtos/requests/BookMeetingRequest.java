package com.schedulo.modules.bookings.dtos.requests;

import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BookMeetingRequest {
    @NotBlank
    private String slug;
    @NotNull
    private DaysOfTheWeek day;
    @Min(0)
    @Max(1439)
    private int startMinute;
    @Min(1)
    @Max(1440)
    private int endMinute;
    @NotBlank
    private String name;
    @NotBlank
    private String description;
}
