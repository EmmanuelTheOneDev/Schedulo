package com.schedulo.common.utils;

import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.schedulo.modules.ai.data.models.AiMessage;
import com.schedulo.modules.ai.data.models.AiModelDecision;
import com.schedulo.modules.ai.data.models.AiSession;
import com.schedulo.modules.ai.dtos.responses.AiBookingBrief;
import com.schedulo.modules.ai.dtos.responses.AiIntakeResponse;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;

import java.util.ArrayList;
import java.util.List;

/** Pure mapping helpers for the AI intake module (kept out of services per project convention). */
public class AiMappers {
    // ADDED for AI reliability: chat envelopes are strict JSON; model-generated JSON is parsed leniently
    // because models occasionally emit unescaped newlines, trailing commas or single quotes.
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final ObjectMapper LENIENT_MAPPER = JsonMapper.builder()
            .enable(JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS)
            .enable(JsonReadFeature.ALLOW_TRAILING_COMMA)
            .enable(JsonReadFeature.ALLOW_SINGLE_QUOTES)
            .build();
    // ADDED for AI reliability: reminder appended on a single retry when the model skips the JSON contract.
    public static final String JSON_REMINDER = "Your previous answer was not a valid JSON object. "
            + "Reply again with ONLY the JSON object (no prose, no markdown) using the keys "
            + "reply, customerName, visitReason, preferredDay, preferredStartMinute, preferredEndMinute, readyToBook.";

    private AiMappers() {
    }

    /** Extracts choices[0].message.content from an OpenAI-compatible chat completion response. */
    public static String parseChatResponse(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            throw new IllegalArgumentException("AI provider returned an empty response");
        }
        try {
            JsonNode node = OBJECT_MAPPER.readTree(rawBody);
            // ADDED: content may be a string or a list of content parts (OpenAI-compatible variants).
            String content = extractMessageContent(node.path("choices").path(0).path("message").path("content"));
            if (content == null || content.isBlank()) {
                throw new IllegalArgumentException("AI provider returned an empty reply");
            }
            return content;
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("AI provider response could not be parsed", exception);
        }
    }

    // ADDED: joins text content parts and tolerates object parts such as {"type":"text","text":"..."}.
    private static String extractMessageContent(JsonNode contentNode) {
        if (contentNode == null || contentNode.isMissingNode() || contentNode.isNull()) {
            return null;
        }
        if (!contentNode.isArray()) {
            return contentNode.asText(null);
        }
        StringBuilder content = new StringBuilder();
        for (JsonNode part : contentNode) {
            if (part == null || part.isNull()) continue;
            if (part.isTextual()) {
                content.append(part.asText());
            } else {
                content.append(part.path("text").asText(""));
            }
        }
        return content.toString();
    }

    /** Parses the model's JSON object, tolerating markdown code fences and surrounding prose. */
    public static AiModelDecision parseModelDecision(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("AI returned an empty reply");
        }
        String json = content.trim();
        if (json.startsWith("```")) {
            int firstNewline = json.indexOf('\n');
            if (firstNewline >= 0) json = json.substring(firstNewline + 1);
            int closingFence = json.lastIndexOf("```");
            if (closingFence >= 0) json = json.substring(0, closingFence);
        }
        int start = json.indexOf('{');
        int end = json.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("AI reply did not contain a JSON object");
        }
        try {
            JsonNode node = LENIENT_MAPPER.readTree(json.substring(start, end + 1));
            AiModelDecision decision = new AiModelDecision();
            // ADDED: accept camelCase (schema) and snake_case aliases emitted by some models.
            decision.setReply(text(node, "reply"));
            decision.setCustomerName(text(node, "customerName", "customer_name"));
            decision.setVisitReason(text(node, "visitReason", "visit_reason"));
            decision.setPreferredDay(text(node, "preferredDay", "preferred_day"));
            decision.setPreferredStartMinute(integer(node, "preferredStartMinute", "preferred_start_minute"));
            decision.setPreferredEndMinute(integer(node, "preferredEndMinute", "preferred_end_minute"));
            decision.setReadyToBook(node.path("readyToBook").asBoolean(node.path("ready_to_book").asBoolean(false)));
            return decision;
        } catch (Exception exception) {
            throw new IllegalArgumentException("AI reply could not be parsed", exception);
        }
    }

    // ADDED: returns a copy of the conversation with a strict JSON reminder appended for one retry.
    public static List<AiMessage> appendJsonReminder(List<AiMessage> messages) {
        List<AiMessage> retryMessages = new ArrayList<>(messages);
        retryMessages.add(new AiMessage("system", JSON_REMINDER));
        return retryMessages;
    }

    /** Merges newly collected fields into the existing brief so answers accumulate across turns. */
    public static AiBookingBrief mergeBrief(AiBookingBrief existing, AiModelDecision decision) {
        AiBookingBrief brief = existing == null ? new AiBookingBrief() : existing;
        if (hasText(decision.getCustomerName())) brief.setCustomerName(decision.getCustomerName().trim());
        if (hasText(decision.getVisitReason())) brief.setVisitReason(decision.getVisitReason().trim());
        DaysOfTheWeek day = parseDay(decision.getPreferredDay());
        if (day != null) brief.setPreferredDay(day.name());
        if (decision.getPreferredStartMinute() != null) brief.setPreferredStartMinute(decision.getPreferredStartMinute());
        if (decision.getPreferredEndMinute() != null) brief.setPreferredEndMinute(decision.getPreferredEndMinute());
        return brief;
    }

    /** Returns the real chunk matching the day (and start minute when supplied), or null. */
    public static AvailableTimeChunkResponse findSlot(
            CheckAvailabilityResponse availability, DaysOfTheWeek day, Integer startMinute) {
        if (availability == null || day == null || availability.getAvailableTimeChunks() == null) return null;
        for (AvailableTimeChunkResponse chunk : availability.getAvailableTimeChunks()) {
            if (chunk != null && day == chunk.getDay()
                    && (startMinute == null || startMinute == chunk.getStartMinute())) {
                return chunk;
            }
        }
        return null;
    }

    /** Returns every real chunk on the chosen day, in the order supplied by BookingService. */
    public static List<AvailableTimeChunkResponse> slotsForDay(
            CheckAvailabilityResponse availability, DaysOfTheWeek day) {
        if (availability == null || day == null || availability.getAvailableTimeChunks() == null) return List.of();
        return availability.getAvailableTimeChunks().stream()
                .filter(chunk -> chunk != null && day == chunk.getDay())
                .toList();
    }

    /** Formats real slots for the system prompt so the model cannot invent times. */
    public static String formatSlotsForPrompt(List<AvailableTimeChunkResponse> slots) {
        if (slots == null || slots.isEmpty()) return "No open slots are available for this provider.";
        StringBuilder formatted = new StringBuilder();
        for (AvailableTimeChunkResponse slot : slots) {
            if (formatted.length() > 0) formatted.append("; ");
            formatted.append(slot.getDay()).append(' ')
                    .append(clock(slot.getStartMinute())).append('-').append(clock(slot.getEndMinute()));
        }
        return formatted.toString();
    }

    /** Builds the model message list: one system prompt, prior transcript, then the latest user message. */
    public static List<AiMessage> buildModelMessages(AiSession session, String systemPrompt, String userMessage) {
        List<AiMessage> messages = new ArrayList<>();
        messages.add(new AiMessage("system", systemPrompt));
        if (session != null && session.getTranscript() != null) {
            for (AiMessage previous : session.getTranscript()) {
                if (previous != null && !"system".equals(previous.getRole())) {
                    messages.add(new AiMessage(previous.getRole(), previous.getContent()));
                }
            }
        }
        messages.add(new AiMessage("user", userMessage));
        return messages;
    }

    /** Maps persisted session state to the API response DTO. */
    public static AiIntakeResponse mapResponse(
            AiSession session, String reply, AvailableTimeChunkResponse proposedSlot,
            List<AvailableTimeChunkResponse> availableSlots, int maxQuestions) {
        AiIntakeResponse response = new AiIntakeResponse();
        response.setSessionId(session.getId());
        response.setReply(reply);
        response.setQuestionCount(session.getTurnCount());
        response.setMaxQuestions(maxQuestions);
        response.setComplete(session.isComplete());
        response.setReadyToBook(session.isReadyToBook());
        response.setBrief(session.getBrief());
        response.setProposedSlot(proposedSlot);
        response.setAvailableSlots(availableSlots == null ? List.of() : availableSlots);
        return response;
    }

    public static DaysOfTheWeek parseDay(String value) {
        if (!hasText(value)) return null;
        try {
            return DaysOfTheWeek.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    // ADDED: reads the first present alias so schema keys and snake_case variants both map.
    private static String text(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.path(field);
            if (!value.isNull() && !value.isMissingNode()) {
                return value.asText();
            }
        }
        return null;
    }

    // ADDED: reads numbers and numeric strings ("540") for minute fields.
    private static Integer integer(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.path(field);
            if (value.isNull() || value.isMissingNode()) continue;
            if (value.isNumber()) return value.intValue();
            if (value.isTextual()) {
                try {
                    return Integer.parseInt(value.asText().trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static String clock(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }
}
