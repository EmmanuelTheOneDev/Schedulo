package com.schedulo.common.utils;

import com.schedulo.modules.ai.data.models.AiMessage;
import com.schedulo.modules.ai.data.models.AiModelDecision;
import com.schedulo.modules.ai.data.models.AiSession;
import com.schedulo.modules.ai.dtos.responses.AiBookingBrief;
import com.schedulo.modules.ai.dtos.responses.AiIntakeResponse;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import com.schedulo.modules.bookings.dtos.response.CheckAvailabilityResponse;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for the AI intake mapper class. */
class AiMappersTest {
    private AvailableTimeChunkResponse chunk(DaysOfTheWeek day, int start, int end) {
        return BookingMappers.mapAvailableTimeChunk(day, start, end);
    }

    private CheckAvailabilityResponse availability(AvailableTimeChunkResponse... chunks) {
        return BookingMappers.mapAvailabilityResponse(List.of(chunks));
    }

    @Test
    void parseModelDecision_readsJsonFields() {
        AiModelDecision decision = AiMappers.parseModelDecision("""
                {"reply":"What day works?","customerName":"Jordan Lee","visitReason":"Massage",\
                "preferredDay":"monday","preferredStartMinute":540,"preferredEndMinute":570,"readyToBook":true}
                """);

        assertEquals("What day works?", decision.getReply());
        assertEquals("Jordan Lee", decision.getCustomerName());
        assertEquals("Massage", decision.getVisitReason());
        assertEquals("monday", decision.getPreferredDay());
        assertEquals(540, decision.getPreferredStartMinute());
        assertEquals(570, decision.getPreferredEndMinute());
        assertTrue(decision.isReadyToBook());
    }

    @Test
    void parseModelDecision_toleratesMarkdownFencesAndProse() {
        AiModelDecision decision = AiMappers.parseModelDecision("""
                Sure!
                ```json
                {"reply":"Monday at 09:00 is open","readyToBook":false}
                ```
                """);

        assertEquals("Monday at 09:00 is open", decision.getReply());
        assertFalse(decision.isReadyToBook());
        assertNull(decision.getPreferredStartMinute());
    }

    @Test
    void parseModelDecision_rejectsEmptyOrInvalidReplies() {
        assertThrows(IllegalArgumentException.class, () -> AiMappers.parseModelDecision(null));
        assertThrows(IllegalArgumentException.class, () -> AiMappers.parseModelDecision("  "));
        assertThrows(IllegalArgumentException.class, () -> AiMappers.parseModelDecision("I cannot help"));
        assertThrows(IllegalArgumentException.class, () -> AiMappers.parseModelDecision("{not json}"));
    }

    @Test
    void parseModelDecision_toleratesLenientJsonAndSnakeCaseAliases() {
        AiModelDecision decision = AiMappers.parseModelDecision("""
                {
                  "reply": "Line one
                Line two",
                  "customer_name": "Jordan Lee",
                  "visit_reason": "Lower back pain",
                  "preferred_day": "tuesday",
                  "preferred_start_minute": "570",
                  "preferred_end_minute": 600,
                  "ready_to_book": true,
                }
                """);

        assertEquals("Line one\nLine two", decision.getReply());
        assertEquals("Jordan Lee", decision.getCustomerName());
        assertEquals("Lower back pain", decision.getVisitReason());
        assertEquals("tuesday", decision.getPreferredDay());
        assertEquals(570, decision.getPreferredStartMinute());
        assertEquals(600, decision.getPreferredEndMinute());
        assertTrue(decision.isReadyToBook());
    }

    @Test
    void parseChatResponse_readsStringAndContentParts() {
        assertEquals("{\"reply\":\"Hi\"}",
                AiMappers.parseChatResponse("{\"choices\":[{\"message\":{\"content\":\"{\\\"reply\\\":\\\"Hi\\\"}\"}}]}"));

        assertEquals("Hello world", AiMappers.parseChatResponse("""
                {"choices":[{"message":{"content":[{"type":"text","text":"Hello "},{"type":"text","text":"world"}]}}]}
                """));

        assertThrows(IllegalArgumentException.class, () -> AiMappers.parseChatResponse(null));
        assertThrows(IllegalArgumentException.class, () -> AiMappers.parseChatResponse("not json"));
        assertThrows(IllegalArgumentException.class, () -> AiMappers.parseChatResponse("{\"choices\":[{\"message\":{\"content\":\"  \"}}]}"));
    }

    @Test
    void appendJsonReminder_addsSystemReminderWithoutMutatingOriginal() {
        List<AiMessage> original = List.of(
                new AiMessage("system", "prompt"),
                new AiMessage("user", "Hi"));

        List<AiMessage> retry = AiMappers.appendJsonReminder(original);

        assertEquals(2, original.size());
        assertEquals(3, retry.size());
        assertEquals("system", retry.get(2).getRole());
        assertEquals(AiMappers.JSON_REMINDER, retry.get(2).getContent());
        assertEquals("Hi", retry.get(1).getContent());
    }

    @Test
    void mergeBrief_keepsExistingValuesAndAddsNewOnes() {
        AiBookingBrief existing = new AiBookingBrief();
        existing.setCustomerName("Jordan Lee");
        AiModelDecision decision = new AiModelDecision();
        decision.setVisitReason("  Lower back pain  ");
        decision.setPreferredDay("wednesday");
        decision.setPreferredStartMinute(600);
        decision.setPreferredEndMinute(630);

        AiBookingBrief merged = AiMappers.mergeBrief(existing, decision);

        assertEquals("Jordan Lee", merged.getCustomerName());
        assertEquals("Lower back pain", merged.getVisitReason());
        assertEquals("WEDNESDAY", merged.getPreferredDay());
        assertEquals(600, merged.getPreferredStartMinute());
        assertEquals(630, merged.getPreferredEndMinute());
    }

    @Test
    void findSlot_returnsOnlyRealChunksMatchingDayAndStart() {
        CheckAvailabilityResponse slots = availability(
                chunk(DaysOfTheWeek.MONDAY, 540, 570),
                chunk(DaysOfTheWeek.MONDAY, 570, 600),
                chunk(DaysOfTheWeek.WEDNESDAY, 600, 630));

        assertEquals(540, AiMappers.findSlot(slots, DaysOfTheWeek.MONDAY, 540).getStartMinute());
        assertEquals(540, AiMappers.findSlot(slots, DaysOfTheWeek.MONDAY, null).getStartMinute());
        assertNull(AiMappers.findSlot(slots, DaysOfTheWeek.MONDAY, 550));
        assertNull(AiMappers.findSlot(slots, DaysOfTheWeek.TUESDAY, 540));
        assertNull(AiMappers.findSlot(null, DaysOfTheWeek.MONDAY, 540));
    }

    @Test
    void slotsForDay_andFormatSlotsForPrompt() {
        CheckAvailabilityResponse slots = availability(
                chunk(DaysOfTheWeek.MONDAY, 540, 570),
                chunk(DaysOfTheWeek.MONDAY, 570, 600),
                chunk(DaysOfTheWeek.WEDNESDAY, 600, 630));

        List<AvailableTimeChunkResponse> monday = AiMappers.slotsForDay(slots, DaysOfTheWeek.MONDAY);
        assertEquals(2, monday.size());
        assertEquals("MONDAY 09:00-09:30; MONDAY 09:30-10:00", AiMappers.formatSlotsForPrompt(monday));
        assertEquals("No open slots are available for this provider.",
                AiMappers.formatSlotsForPrompt(AiMappers.slotsForDay(slots, DaysOfTheWeek.SUNDAY)));
        assertTrue(AiMappers.slotsForDay(null, DaysOfTheWeek.MONDAY).isEmpty());
    }

    @Test
    void buildModelMessages_prependsSystemPromptAndPriorTranscript() {
        AiSession session = new AiSession();
        session.setTranscript(new java.util.ArrayList<>(List.of(
                new AiMessage("system", "old prompt"),
                new AiMessage("user", "Hi"),
                new AiMessage("assistant", "What is your name?"))));

        List<AiMessage> messages = AiMappers.buildModelMessages(session, "new prompt", "Jordan");

        assertEquals(4, messages.size());
        assertEquals("system", messages.get(0).getRole());
        assertEquals("new prompt", messages.get(0).getContent());
        assertEquals("Hi", messages.get(1).getContent());
        assertEquals("What is your name?", messages.get(2).getContent());
        assertEquals("user", messages.get(3).getRole());
        assertEquals("Jordan", messages.get(3).getContent());
    }

    @Test
    void mapResponse_copiesPersistedState() {
        AiSession session = new AiSession();
        session.setId("session-1");
        session.setTurnCount(3);
        session.setComplete(true);
        session.setReadyToBook(true);
        AiBookingBrief brief = new AiBookingBrief();
        brief.setCustomerName("Jordan Lee");
        session.setBrief(brief);
        AvailableTimeChunkResponse proposed = chunk(DaysOfTheWeek.MONDAY, 540, 570);

        AiIntakeResponse response = AiMappers.mapResponse(session, "Confirmed?", proposed, List.of(proposed), 10);

        assertEquals("session-1", response.getSessionId());
        assertEquals("Confirmed?", response.getReply());
        assertEquals(3, response.getQuestionCount());
        assertEquals(10, response.getMaxQuestions());
        assertTrue(response.isComplete());
        assertTrue(response.isReadyToBook());
        assertEquals("Jordan Lee", response.getBrief().getCustomerName());
        assertEquals(proposed, response.getProposedSlot());
        assertEquals(1, response.getAvailableSlots().size());
    }

    @Test
    void parseDay_acceptsCaseInsensitiveDayNames() {
        assertEquals(DaysOfTheWeek.FRIDAY, AiMappers.parseDay(" friday "));
        assertNull(AiMappers.parseDay("Funday"));
        assertNull(AiMappers.parseDay(null));
    }
}
