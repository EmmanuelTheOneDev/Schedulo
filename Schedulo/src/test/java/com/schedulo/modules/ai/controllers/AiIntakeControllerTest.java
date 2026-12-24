package com.schedulo.modules.ai.controllers;

import com.schedulo.common.exceptions.AiServiceException;
import com.schedulo.common.exceptions.GlobalExceptionHandler;
import com.schedulo.common.exceptions.InvalidBookingRequestException;
import com.schedulo.common.exceptions.ProviderDoesNotExistException;
import com.schedulo.modules.ai.dtos.requests.AiIntakeRequest;
import com.schedulo.modules.ai.dtos.responses.AiIntakeResponse;
import com.schedulo.modules.ai.services.AiIntakeService;
import com.schedulo.modules.bookings.dtos.response.AvailableTimeChunkResponse;
import com.schedulo.modules.provider.data.enums.DaysOfTheWeek;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class AiIntakeControllerTest {
    private AiIntakeService aiIntakeService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        aiIntakeService = mock(AiIntakeService.class);
        mockMvc = standaloneSetup(new AiIntakeController(aiIntakeService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @SneakyThrows
    void testThatInvalidIntakeRequest_returnsBadRequest() {
        mockMvc.perform(post("/api/ai/intake")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(aiIntakeService);
    }

    @Test
    @SneakyThrows
    void testThatTooLongMessage_returnsBadRequest() {
        mockMvc.perform(post("/api/ai/intake")
                        .contentType("application/json")
                        .content("""
                                {"slug":"clay-clinic","message":"%s"}
                                """.formatted("x".repeat(1001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(aiIntakeService);
    }

    @Test
    @SneakyThrows
    void testThatValidIntake_returnsProposedSlotAndBrief() {
        AiIntakeResponse response = new AiIntakeResponse();
        response.setSessionId("session-1");
        response.setReply("Monday at 09:00 is open. Confirm to book.");
        response.setQuestionCount(3);
        response.setMaxQuestions(10);
        response.setReadyToBook(true);
        AvailableTimeChunkResponse slot = new AvailableTimeChunkResponse();
        slot.setDay(DaysOfTheWeek.MONDAY);
        slot.setStartMinute(540);
        slot.setEndMinute(570);
        response.setProposedSlot(slot);
        response.setAvailableSlots(List.of(slot));
        when(aiIntakeService.intake(any(AiIntakeRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/ai/intake")
                        .contentType("application/json")
                        .content("""
                                {"slug":"clay-clinic","message":"Monday at 9am please"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.sessionId").value("session-1"))
                .andExpect(jsonPath("$.data.readyToBook").value(true))
                .andExpect(jsonPath("$.data.proposedSlot.startMinute").value(540))
                .andExpect(jsonPath("$.data.maxQuestions").value(10));

        ArgumentCaptor<AiIntakeRequest> captor = ArgumentCaptor.forClass(AiIntakeRequest.class);
        verify(aiIntakeService).intake(captor.capture());
        assertEquals("clay-clinic", captor.getValue().getSlug());
        assertEquals("Monday at 9am please", captor.getValue().getMessage());
    }

    @Test
    @SneakyThrows
    void testThatUnknownProvider_returnsNotFound() {
        when(aiIntakeService.intake(any(AiIntakeRequest.class)))
                .thenThrow(new ProviderDoesNotExistException("Provider with slug unknown does not exist"));

        mockMvc.perform(post("/api/ai/intake")
                        .contentType("application/json")
                        .content("""
                                {"slug":"unknown","message":"Hi"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(false));
    }

    @Test
    @SneakyThrows
    void testThatInvalidSession_returnsBadRequest() {
        when(aiIntakeService.intake(any(AiIntakeRequest.class)))
                .thenThrow(new InvalidBookingRequestException("AI session does not exist"));

        mockMvc.perform(post("/api/ai/intake")
                        .contentType("application/json")
                        .content("""
                                {"slug":"clay-clinic","sessionId":"missing","message":"Hi"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));
    }

    @Test
    @SneakyThrows
    void testThatAiProviderFailure_returnsBadGateway() {
        when(aiIntakeService.intake(any(AiIntakeRequest.class)))
                .thenThrow(new AiServiceException("AI provider request failed"));

        mockMvc.perform(post("/api/ai/intake")
                        .contentType("application/json")
                        .content("""
                                {"slug":"clay-clinic","message":"Hi"}
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(false))
                .andExpect(jsonPath("$.data").value("AI provider request failed"));
    }
}
