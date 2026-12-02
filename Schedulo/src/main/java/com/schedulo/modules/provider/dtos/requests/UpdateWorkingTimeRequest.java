package com.schedulo.modules.provider.dtos.requests;

import lombok.Data;

@Data
public class UpdateWorkingTimeRequest {
    private String userId;
    private int rangeStartMinute;
    private int rangeEndMinute;
}