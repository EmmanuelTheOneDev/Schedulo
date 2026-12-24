package com.schedulo.modules.ai.dtos.responses;

import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import lombok.Data;

import java.util.List;

/** Conversation reply plus the proposed slot (or real alternatives) for explicit confirmation. */
@Data
public class AiIntakeResponse {
    private String sessionId;
    private String reply;
    private int questionCount;
    private int maxQuestions;
    private boolean complete;
    private boolean readyToBook;
    private AiBookingBrief brief;
    private AvailableTimeChunkResponse proposedSlot;
    private List<AvailableTimeChunkResponse> availableSlots;
}
