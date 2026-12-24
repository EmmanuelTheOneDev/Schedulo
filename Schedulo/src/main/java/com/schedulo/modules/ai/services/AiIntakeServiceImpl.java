package com.schedulo.modules.ai.services;

import com.schedulo.common.exceptions.AiServiceException;
import com.schedulo.common.exceptions.InvalidBookingRequestException;
import com.schedulo.common.utils.AiMappers;
import com.schedulo.modules.ai.dtos.responses.AiBookingBrief;
import com.schedulo.modules.ai.data.models.AiMessage;
import com.schedulo.modules.ai.data.models.AiModelDecision;
import com.schedulo.modules.ai.data.models.AiSession;
import com.schedulo.modules.ai.data.repositories.AiSessionRepository;
import com.schedulo.modules.ai.dtos.requests.AiIntakeRequest;
import com.schedulo.modules.ai.dtos.responses.AiIntakeResponse;
import com.schedulo.modules.ai.ports.AiChatClient;
import com.schedulo.modules.ai.ports.AvailabilityProvider;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Orchestrates intake turns, real-slot validation and brief persistence. Never creates bookings. */
@Service
public class AiIntakeServiceImpl implements AiIntakeService {
    private final AiChatClient aiChatClient;
    private final AvailabilityProvider availabilityProvider;
    private final AiSessionRepository sessionRepository;
    private final int maxQuestions;

    public AiIntakeServiceImpl(
            AiChatClient aiChatClient,
            AvailabilityProvider availabilityProvider,
            AiSessionRepository sessionRepository,
            @Value("${ai.max-questions:10}") int maxQuestions) {
        this.aiChatClient = aiChatClient;
        this.availabilityProvider = availabilityProvider;
        this.sessionRepository = sessionRepository;
        this.maxQuestions = maxQuestions;
    }

    @Override
    public AiIntakeResponse intake(AiIntakeRequest request) {
        if (request == null || request.getSlug() == null || request.getSlug().isBlank()) {
            throw new InvalidBookingRequestException("Provider slug is required");
        }
        String slug = request.getSlug().trim();
        AiSession session = loadOrCreate(request, slug);
        CheckAvailabilityResponse availability = availabilityProvider.getAvailability(slug);
        DaysOfTheWeek day = AiMappers.parseDay(session.briefOrCreate().getPreferredDay());
        List<AvailableTimeChunkResponse> daySlots = AiMappers.slotsForDay(availability, day);

        if (session.isComplete() || session.getTurnCount() >= maxQuestions) {
            String limitReply = session.getProposedSlot() != null
                    ? "This intake is complete. Please confirm the proposed time or choose another open slot."
                    : "We have reached the maximum of " + maxQuestions
                            + " questions. Here is the brief gathered so far; please confirm an open slot.";
            session.setComplete(true);
            sessionRepository.save(session);
            return AiMappers.mapResponse(
                    session, limitReply, session.getProposedSlot(), daySlots, maxQuestions);
        }

        String systemPrompt = buildSystemPrompt(slug, availability);
        List<AiMessage> messages =
                AiMappers.buildModelMessages(session, systemPrompt, request.getMessage().trim());
        // ADDED for AI reliability: retries once with a strict JSON reminder before failing the turn.
        ModelTurn turn = requestModelDecision(session.getId(), messages);
        String content = turn.content();
        AiModelDecision decision = turn.decision();

        AiBookingBrief brief = AiMappers.mergeBrief(session.briefOrCreate(), decision);
        session.setBrief(brief);
        day = AiMappers.parseDay(brief.getPreferredDay());
        daySlots = AiMappers.slotsForDay(availability, day);

        boolean briefComplete = hasText(brief.getCustomerName()) && hasText(brief.getVisitReason());
        boolean requestedExactTime = brief.getPreferredStartMinute() != null;
        AvailableTimeChunkResponse proposed = decision.isReadyToBook() && briefComplete && requestedExactTime
                ? AiMappers.findSlot(availability, day, brief.getPreferredStartMinute())
                : null;

        String reply = hasText(decision.getReply()) ? decision.getReply().trim() : "What time works for you?";
        if (proposed == null && day != null && daySlots.isEmpty()) {
            reply += "\nThere are no open slots on " + day.name() + " for this provider.";
        } else if (proposed == null && day != null) {
            reply += "\nOpen times on " + day.name() + ": " + AiMappers.formatSlotsForPrompt(daySlots) + ".";
        }

        session.setTurnCount(session.getTurnCount() + 1);
        session.transcriptOrCreate().add(new AiMessage("user", request.getMessage().trim()));
        // ADDED for AI reliability: replay the model's own JSON answer instead of plain prose so
        // later turns keep the required JSON response shape.
        session.transcriptOrCreate().add(new AiMessage("assistant", content.trim()));
        session.setProposedSlot(proposed);
        session.setReadyToBook(proposed != null);
        session.setComplete(proposed != null || session.getTurnCount() >= maxQuestions);
        session.setUpdatedAt(Instant.now());
        sessionRepository.save(session);

        return AiMappers.mapResponse(session, reply, proposed, daySlots, maxQuestions);
    }

    // ADDED for AI reliability: up to two attempts; the second appends a JSON-only reminder.
    private ModelTurn requestModelDecision(String sessionId, List<AiMessage> messages) {
        IllegalArgumentException parseError = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            List<AiMessage> attemptMessages = attempt == 0 ? messages : AiMappers.appendJsonReminder(messages);
            String content = callModel(sessionId, attemptMessages);
            try {
                return new ModelTurn(content, AiMappers.parseModelDecision(content));
            } catch (IllegalArgumentException exception) {
                parseError = exception;
            }
        }
        throw new AiServiceException("AI reply could not be understood", parseError);
    }

    // ADDED: wraps transport and runtime failures as the AI service exception.
    private String callModel(String sessionId, List<AiMessage> messages) {
        try {
            return aiChatClient.chat(sessionId, messages);
        } catch (AiServiceException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new AiServiceException("AI provider is unavailable", exception);
        }
    }

    // ADDED: carries both the raw model JSON (kept in the transcript) and the parsed decision.
    private record ModelTurn(String content, AiModelDecision decision) {
    }

    private AiSession loadOrCreate(AiIntakeRequest request, String slug) {
        if (request.getSessionId() == null || request.getSessionId().isBlank()) {
            AiSession session = new AiSession();
            session.setId(UUID.randomUUID().toString());
            session.setSlug(slug);
            session.setUpdatedAt(Instant.now());
            return session;
        }
        AiSession session = sessionRepository.findById(request.getSessionId())
                .orElseThrow(() -> new InvalidBookingRequestException("AI session does not exist"));
        if (!slug.equals(session.getSlug())) {
            throw new InvalidBookingRequestException("AI session belongs to a different provider");
        }
        return session;
    }

    private String buildSystemPrompt(String slug, CheckAvailabilityResponse availability) {
        return """
                You are Schedulo's booking assistant for provider "%s".
                Collect a short booking brief for the provider in at most %d questions total:
                the customer's name, the reason for the visit, the preferred day, and a convenient time.
                Ask at most ONE short, friendly question per reply.

                These are the ONLY real open slots (day HH:MM-HH:MM, minutes from midnight):
                %s

                Never invent a time or promise that a booking is confirmed.
                Every reply, including follow-up questions, MUST be ONLY a single JSON object with
                exactly these keys (no markdown fences and no prose outside the JSON):
                {"reply":"string","customerName":"string or null","visitReason":"string or null",\
                "preferredDay":"MONDAY or other day name or null",\
                "preferredStartMinute":integer or null,"preferredEndMinute":integer or null,\
                "readyToBook":true or false}

                Set unknown fields to null. Set readyToBook to true ONLY when the customer has provided
                their name, visit reason, preferred day AND a convenient time that exactly matches one
                of the real open slots (same day and same startMinute).
                If the requested time is not available, set readyToBook to false, say so, and offer
                real alternative slots from the chosen day in "reply".
                The customer will confirm the booking on the next screen; you never create bookings.
                """.formatted(slug, maxQuestions,
                AiMappers.formatSlotsForPrompt(availability.getAvailableTimeChunks()));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
