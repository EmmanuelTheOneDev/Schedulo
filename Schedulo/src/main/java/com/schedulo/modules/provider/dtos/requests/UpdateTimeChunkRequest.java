package com.schedulo.modules.provider.dtos.requests;

import lombok.Data;

@Data
public class UpdateTimeChunkRequest {
    private String userId;
    private int durationInMinutes;
}