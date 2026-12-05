package com.schedulo.modules.bookings.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CheckAvailabilityRequest {
    @NotBlank
    private String slug;
}
