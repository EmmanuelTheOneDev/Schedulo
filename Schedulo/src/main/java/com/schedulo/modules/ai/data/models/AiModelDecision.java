package com.schedulo.modules.ai.data.models;

import lombok.Data;

/** Structured intake decision parsed from the model's JSON reply. */
@Data
public class AiModelDecision {
    private String reply;
    private String customerName;
    private String visitReason;
    private String preferredDay;
    private Integer preferredStartMinute;
    private Integer preferredEndMinute;
    private boolean readyToBook;
}
