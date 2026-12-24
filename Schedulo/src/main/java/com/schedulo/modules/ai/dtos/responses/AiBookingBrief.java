package com.schedulo.modules.ai.dtos.responses;

import lombok.Data;

/** Details about the customer and their visit that are handed to the provider. */
@Data
public class AiBookingBrief {
    private String customerName;
    private String visitReason;
    private String preferredDay;
    private Integer preferredStartMinute;
    private Integer preferredEndMinute;
}
