package com.schedulo.modules.ai.services;

import com.schedulo.modules.ai.dtos.requests.AiIntakeRequest;
import com.schedulo.modules.ai.dtos.responses.AiIntakeResponse;

/** Conversation-only intake; booking itself stays in BookingService. */
public interface AiIntakeService {
    AiIntakeResponse intake(AiIntakeRequest request);
}
