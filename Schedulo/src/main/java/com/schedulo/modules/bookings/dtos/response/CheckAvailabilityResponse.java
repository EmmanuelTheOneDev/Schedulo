package com.schedulo.modules.bookings.dtos.response;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CheckAvailabilityResponse {
    private List<AvailableTimeChunkResponse> availableTimeChunks = new ArrayList<>();
}
