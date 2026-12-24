package com.schedulo.modules.ai.services;

import com.schedulo.common.exceptions.AiServiceException;
import com.schedulo.common.exceptions.InvalidBookingRequestException;
import com.schedulo.common.exceptions.ProviderDoesNotExistException;
import com.schedulo.common.utils.AiMappers;
import com.schedulo.common.utils.ProviderMappers;
import com.schedulo.modules.ai.data.models.AiMessage;
import com.schedulo.modules.ai.data.repositories.AiSessionRepository;
import com.schedulo.modules.ai.dtos.requests.AiIntakeRequest;
import com.schedulo.modules.ai.dtos.responses.AiIntakeResponse;
import com.schedulo.modules.ai.ports.AiChatClient;
import com.schedulo.modules.bookings.data.enums.BookingStatus;
import com.schedulo.modules.bookings.data.models.Booking;
import com.schedulo.modules.bookings.data.repository.BookingRepository;
import com.schedulo.modules.bookings.services.BookingService;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import com.schedulo.modules.provider.data.models.Provider;
import com.schedulo.modules.provider.data.repository.ProviderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Integration tests for the intake conversation using real availability from MongoDB. */
@SpringBootTest(properties = "ai.api-key=test-key")
@Import(AiIntakeServiceImplTest.AiTestConfiguration.class)
class AiIntakeServiceImplTest {
    @Autowired
    private AiIntakeServiceImpl aiIntakeService;

    @Autowired
    private RecordingAiChatClient aiChatClient;

    @Autowired
    private AiSessionRepository aiSessionRepository;

    @Autowired
    private ProviderRepository providerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingService bookingService;

    private String slug;
    private long initialBookingCount;

    @TestConfiguration
    static class AiTestConfiguration {
        @Bean
        @Primary
        RecordingAiChatClient recordingAiChatClient() {
            return new RecordingAiChatClient();
        }
    }

    static class RecordingAiChatClient implements AiChatClient {
        private final List<String> replies = new ArrayList<>();
        private final List<List<AiMessage>> receivedMessages = new ArrayList<>();

        void enqueue(String reply) {
            replies.add(reply);
        }

        List<AiMessage> lastMessages() {
            return receivedMessages.get(receivedMessages.size() - 1);
        }

        int callCount() {
            return receivedMessages.size();
        }

        void reset() {
            replies.clear();
            receivedMessages.clear();
        }

        @Override
        public String chat(String sessionId, List<AiMessage> messages) {
            receivedMessages.add(messages);
            if (replies.isEmpty()) {
                throw new IllegalStateException("No test reply queued");
            }
            return replies.remove(0);
        }
    }

    @BeforeEach
    void setUp() {
        aiSessionRepository.deleteAll();
        aiChatClient.reset();
        slug = "ai-clinic-" + UUID.randomUUID();
        initialBookingCount = bookingRepository.count();
        Provider provider = new Provider();
        provider.setUserId("ai-provider-user");
        provider.setSlug(slug);
        provider.setBusinessName("AI Clinic");
        provider.setServiceName("Massage");
        provider.setTimeZone("GMT+01:00");
        provider.setPricePerChunk(new BigDecimal("5000.00"));
        provider.setTimeChunk(new com.schedulo.modules.provider.data.models.TimeChunk(30));
        // Open MONDAY only (09:00-10:00) so tests can verify real-slot enforcement.
        com.schedulo.modules.provider.data.models.DayRule monday =
                ProviderMappers.mapWeekRules(540, 600).stream()
                        .filter(rule -> rule.getDay() == DaysOfTheWeek.MONDAY)
                        .findFirst().orElseThrow();
        provider.setWeekRules(List.of(monday));
        providerRepository.save(provider);
    }

    @AfterEach
    void cleanUp() {
        aiSessionRepository.deleteAll();
        bookingRepository.deleteAll(bookingRepository.findAllBySlugAndStatus(slug, BookingStatus.CONFIRMED));
        providerRepository.findBySlug(slug).ifPresent(providerRepository::delete);
        aiChatClient.reset();
    }

    private AiIntakeRequest request(String message) {
        AiIntakeRequest request = new AiIntakeRequest();
        request.setSlug(slug);
        request.setMessage(message);
        return request;
    }

    private void occupyFirstMondaySlot() {
        Booking booking = new Booking();
        booking.setSlug(slug);
        booking.setBookingId(slug + "-occupied");
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setDay(DaysOfTheWeek.MONDAY);
        booking.setStartMinute(540);
        booking.setEndMinute(570);
        booking.setCustomerName("Existing customer");
        booking.setProviderUserId("ai-provider-user");
        booking.setProviderName("AI Clinic");
        booking.setServiceName("Massage");
        bookingRepository.save(booking);
    }

    @Test
    void intake_rejectsModelInventedSlotAndReturnsRealAlternatives() {
        occupyFirstMondaySlot();
        aiChatClient.enqueue("""
                {"reply":"Monday at 09:00 is open","customerName":"Jordan Lee",\
                "visitReason":"First visit","preferredDay":"MONDAY",\
                "preferredStartMinute":540,"preferredEndMinute":570,"readyToBook":true}
                """);

        AiIntakeResponse response = aiIntakeService.intake(request("Can I come Monday at 9?"));

        assertNotNull(response.getSessionId());
        assertEquals(1, response.getQuestionCount());
        assertEquals(10, response.getMaxQuestions());
        assertFalse(response.isComplete());
        assertFalse(response.isReadyToBook());
        assertNull(response.getProposedSlot());
        assertEquals(1, response.getAvailableSlots().size());
        assertEquals(570, response.getAvailableSlots().get(0).getStartMinute());
        assertEquals(600, response.getAvailableSlots().get(0).getEndMinute());
        assertTrue(response.getReply().contains("09:30-10:00"));
        assertEquals("Jordan Lee", response.getBrief().getCustomerName());
        assertEquals("First visit", response.getBrief().getVisitReason());
        assertEquals("MONDAY", response.getBrief().getPreferredDay());

        String prompt = aiChatClient.lastMessages().get(0).getContent();
        assertTrue(prompt.contains("MONDAY 09:30-10:00"));
        assertFalse(prompt.contains("MONDAY 09:00-09:30"));
        assertEquals(initialBookingCount + 1, bookingRepository.count());
    }

    @Test
    void intake_proposesMatchingRealSlotAndPersistsSessionWithoutBooking() {
        aiChatClient.enqueue("""
                {"reply":"Monday at 09:30 is open. Please confirm.","customerName":"Jordan Lee",\
                "visitReason":"Lower back pain","preferredDay":"MONDAY",\
                "preferredStartMinute":570,"preferredEndMinute":600,"readyToBook":true}
                """);

        AiIntakeResponse response = aiIntakeService.intake(request("Monday at 9:30 works"));

        assertTrue(response.isReadyToBook());
        assertTrue(response.isComplete());
        assertNotNull(response.getProposedSlot());
        assertEquals(DaysOfTheWeek.MONDAY, response.getProposedSlot().getDay());
        assertEquals(570, response.getProposedSlot().getStartMinute());
        assertEquals(600, response.getProposedSlot().getEndMinute());
        assertEquals(2, response.getAvailableSlots().size());
        assertTrue(aiSessionRepository.findById(response.getSessionId()).isPresent());
        // The AI never writes a booking; the customer must confirm via BookingController.
        assertEquals(initialBookingCount, bookingRepository.count());

        AiIntakeRequest followUp = request("Yes");
        followUp.setSessionId(response.getSessionId());
        AiIntakeResponse afterComplete = aiIntakeService.intake(followUp);
        assertTrue(afterComplete.isComplete());
        assertTrue(afterComplete.isReadyToBook());
        assertEquals(1, aiChatClient.callCount());
    }

    @Test
    void intake_continuesBriefAcrossTurns() {
        aiChatClient.enqueue("""
                {"reply":"Nice to meet you, Jordan. What is the visit about?","customerName":"Jordan Lee"}
                """);
        AiIntakeResponse first = aiIntakeService.intake(request("My name is Jordan"));
        assertEquals("Jordan Lee", first.getBrief().getCustomerName());
        assertNull(first.getBrief().getVisitReason());
        assertFalse(first.isComplete());

        aiChatClient.enqueue("""
                {"reply":"Which day works for you?","visitReason":"First visit"}
                """);
        AiIntakeRequest second = request("A lower back massage");
        second.setSessionId(first.getSessionId());
        AiIntakeResponse result = aiIntakeService.intake(second);

        assertEquals("Jordan Lee", result.getBrief().getCustomerName());
        assertEquals("First visit", result.getBrief().getVisitReason());
        assertEquals(2, result.getQuestionCount());
        assertEquals("user", aiChatClient.lastMessages().get(3).getRole());
        assertEquals("A lower back massage", aiChatClient.lastMessages().get(3).getContent());
    }

    @Test
    void intake_whenChosenDayHasNoOpenSlots_reportsNoSlots() {
        aiChatClient.enqueue("""
                {"reply":"Tuesday is not available","preferredDay":"TUESDAY","readyToBook":false}
                """);

        AiIntakeResponse response = aiIntakeService.intake(request("Tuesday?"));

        assertFalse(response.isReadyToBook());
        assertNull(response.getProposedSlot());
        assertTrue(response.getAvailableSlots().isEmpty());
        assertTrue(response.getReply().contains("no open slots on TUESDAY"));
    }

    @Test
    void intake_stopsAfterMaximumQuestions() {
        AiIntakeServiceImpl limitedService = new AiIntakeServiceImpl(
                aiChatClient, new BookingAvailabilityAdapter(bookingService), aiSessionRepository, 3);
        for (int turn = 0; turn < 3; turn++) {
            aiChatClient.enqueue("{\"reply\":\"Question " + turn + "\",\"customerName\":\"Jordan Lee\"}");
        }

        AiIntakeResponse last = limitedService.intake(request("Start"));
        String sessionId = last.getSessionId();
        assertNotNull(sessionId);
        for (int turn = 1; turn < 3; turn++) {
            AiIntakeRequest next = request("Answer " + turn);
            next.setSessionId(sessionId);
            last = limitedService.intake(next);
        }

        assertEquals(3, aiChatClient.callCount());
        assertEquals(3, last.getQuestionCount());
        assertTrue(last.isComplete());
        assertEquals(3, last.getMaxQuestions());
        assertFalse(last.isReadyToBook());
        assertEquals(3, aiChatClient.callCount());

        AiIntakeRequest extra = request("One more question");
        extra.setSessionId(sessionId);
        AiIntakeResponse finalResponse = limitedService.intake(extra);
        assertEquals(3, finalResponse.getQuestionCount());
        assertTrue(finalResponse.getReply().contains("maximum of 3 questions"));
        assertEquals(3, aiChatClient.callCount());
    }

    @Test
    void intake_withUnknownSessionOrDifferentProvider_throws() {
        AiIntakeRequest unknown = request("Hi");
        unknown.setSessionId("missing-session");
        assertThrows(InvalidBookingRequestException.class, () -> aiIntakeService.intake(unknown));

        aiChatClient.enqueue("{\"reply\":\"Hi\"}");
        AiIntakeResponse created = aiIntakeService.intake(request("Hi"));
        AiIntakeRequest wrongProvider = request("Hi");
        wrongProvider.setSessionId(created.getSessionId());
        wrongProvider.setSlug("other-provider");
        assertThrows(InvalidBookingRequestException.class, () -> aiIntakeService.intake(wrongProvider));
    }

    @Test
    void intake_withUnparseableModelReply_throwsAiServiceException() {
        aiChatClient.enqueue("I am unable to output JSON");
        aiChatClient.enqueue("Still unable to output JSON");

        assertThrows(AiServiceException.class, () -> aiIntakeService.intake(request("Hi")));
        assertEquals(2, aiChatClient.callCount());
    }

    @Test
    void intake_retriesOnceWhenModelReplyIsNotJson_andStoresJsonTranscript() {
        aiChatClient.enqueue("Which day works for you?");
        String validJson = """
                {"reply":"Nice to meet you, Jordan. What day works?","customerName":"Jordan Lee"}
                """;
        aiChatClient.enqueue(validJson);

        AiIntakeResponse first = aiIntakeService.intake(request("My name is Jordan"));

        assertEquals("Jordan Lee", first.getBrief().getCustomerName());
        assertEquals(1, first.getQuestionCount());
        assertEquals(2, aiChatClient.callCount());
        AiMessage reminder = aiChatClient.lastMessages().get(aiChatClient.lastMessages().size() - 1);
        assertEquals("system", reminder.getRole());
        assertEquals(AiMappers.JSON_REMINDER, reminder.getContent());

        aiChatClient.enqueue("{\"reply\":\"Which day works for you?\"}");
        AiIntakeRequest second = request("Monday please");
        second.setSessionId(first.getSessionId());
        AiIntakeResponse result = aiIntakeService.intake(second);

        assertEquals(2, result.getQuestionCount());
        assertEquals("assistant", aiChatClient.lastMessages().get(2).getRole());
        assertEquals(validJson.trim(), aiChatClient.lastMessages().get(2).getContent());
        assertEquals("Monday please", aiChatClient.lastMessages().get(3).getContent());
    }

    @Test
    void intake_withUnknownProvider_throwsProviderDoesNotExistException() {
        AiIntakeRequest unknown = request("Hi");
        unknown.setSlug("no-such-provider-" + UUID.randomUUID());

        assertThrows(ProviderDoesNotExistException.class, () -> aiIntakeService.intake(unknown));
        assertEquals(0, aiChatClient.callCount());
    }
}
