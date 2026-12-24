package com.schedulo.modules.ai.data.models;

import com.schedulo.modules.ai.dtos.responses.AiBookingBrief;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Persisted intake state: brief collected for the provider, transcript and turn count. */
@Data
@Document(collection = "ai_sessions")
public class AiSession {
    @Id
    private String id;
    private String slug;
    private int turnCount;
    private boolean complete;
    private boolean readyToBook;
    private AiBookingBrief brief;
    private AvailableTimeChunkResponse proposedSlot;
    private List<AiMessage> transcript = new ArrayList<>();
    private Instant updatedAt;

    public AiBookingBrief briefOrCreate() {
        if (brief == null) brief = new AiBookingBrief();
        return brief;
    }

    public List<AiMessage> transcriptOrCreate() {
        if (transcript == null) transcript = new ArrayList<>();
        return transcript;
    }
}
