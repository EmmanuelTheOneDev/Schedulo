package com.schedulo.modules.ai.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Customer message to the intake assistant. Booking is never performed by this endpoint. */
@Data
public class AiIntakeRequest {
    @NotBlank(message = "Provider slug is required")
    private String slug;

    /** Omit on the first message to start a new intake conversation. */
    private String sessionId;

    @NotBlank(message = "Message is required")
    @Size(max = 1000, message = "Message must be at most 1000 characters")
    private String message;
}
