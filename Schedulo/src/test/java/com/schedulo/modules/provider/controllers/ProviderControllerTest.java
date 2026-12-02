package com.schedulo.modules.provider.controllers;

import com.schedulo.common.exceptions.GlobalExceptionHandler;
import com.schedulo.modules.provider.dtos.requests.RegisterServiceRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateBusinessNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdatePricePerChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateServiceNameRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateTimeChunkRequest;
import com.schedulo.modules.provider.dtos.requests.UpdateWorkingTimeRequest;
import com.schedulo.modules.provider.dtos.responses.RegisterServiceResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateBusinessNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdatePricePerChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateServiceNameResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateTimeChunkResponse;
import com.schedulo.modules.provider.dtos.responses.UpdateWorkingTimeResponse;
import com.schedulo.modules.provider.services.ProviderService;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ProviderControllerTest {
    private ProviderService providerService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        providerService = mock(ProviderService.class);
        mockMvc = standaloneSetup(new ProviderController(providerService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @SneakyThrows
    void testThatInvalidRegisterRequest_returnsBadRequest() {
        mockMvc.perform(post("/api/userId/new-service-name")
                        .contentType("application/json")
                        .content("""
                                {
                                "userId":"",
                                "businessName":"Lagos Wellness",
                                "serviceName":"Consultation",
                                "durationInMinutes":45,
                                "price":12500.00,
                                "rangeStartMinute":540,
                                "rangeEndMinute":1020
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(providerService);
    }

    @Test
    @SneakyThrows
    void testThatZeroDurationRegisterRequest_returnsBadRequest() {
        mockMvc.perform(post("/api/userId/new-service-name")
                        .contentType("application/json")
                        .content("""
                                {
                                "userId":"user-123",
                                "businessName":"Lagos Wellness",
                                "serviceName":"Consultation",
                                "durationInMinutes":0,
                                "price":12500.00,
                                "rangeStartMinute":540,
                                "rangeEndMinute":1020
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(providerService);
    }

    @Test
    @SneakyThrows
    void testThatValidRegisterRequest_returnsCreated() {
        RegisterServiceResponse response = new RegisterServiceResponse();
        response.setUserId("provider-123");
        response.setSlug("lagos-wellness");
        when(providerService.registerService(any(RegisterServiceRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/userId/new-service-name")
                        .contentType("application/json")
                        .content("""
                                {
                                "userId":"user-123",
                                "businessName":"Lagos Wellness",
                                "serviceName":"Consultation",
                                "durationInMinutes":45,
                                "price":12500.00,
                                "rangeStartMinute":540,
                                "rangeEndMinute":1020
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.userId").value("provider-123"))
                .andExpect(jsonPath("$.data.slug").value("lagos-wellness"));

        ArgumentCaptor<RegisterServiceRequest> requestCaptor = ArgumentCaptor.forClass(RegisterServiceRequest.class);
        verify(providerService).registerService(requestCaptor.capture());
        assertEquals("user-123", requestCaptor.getValue().getUserId());
        assertEquals("Lagos Wellness", requestCaptor.getValue().getBusinessName());
        assertEquals("Consultation", requestCaptor.getValue().getServiceName());
        assertEquals(45, requestCaptor.getValue().getDurationInMinutes());
        assertEquals(new BigDecimal("12500.00"), requestCaptor.getValue().getPrice());
        assertEquals(540, requestCaptor.getValue().getRangeStartMinute());
        assertEquals(1020, requestCaptor.getValue().getRangeEndMinute());
    }

    @Test
    @SneakyThrows
    void testThatBusinessNameUpdate_returnsOk() {
        UpdateBusinessNameResponse response = new UpdateBusinessNameResponse();
        response.setUpdatedSlug("new-business-name");
        when(providerService.updateBusinessName(any(UpdateBusinessNameRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/userId/business-name")
                        .contentType("application/json")
                        .content("""
                                {
                                "userId":"user-123",
                                "businessName":"New Business Name"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.updatedSlug").value("new-business-name"));

        ArgumentCaptor<UpdateBusinessNameRequest> requestCaptor = ArgumentCaptor.forClass(UpdateBusinessNameRequest.class);
        verify(providerService).updateBusinessName(requestCaptor.capture());
        assertEquals("user-123", requestCaptor.getValue().getUserId());
        assertEquals("New Business Name", requestCaptor.getValue().getBusinessName());
    }

    @Test
    @SneakyThrows
    void testThatServiceNameUpdate_returnsOk() {
        UpdateServiceNameResponse response = new UpdateServiceNameResponse();
        response.setStatus(true);
        when(providerService.updateServiceName(any(UpdateServiceNameRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/userId/update-service-name")
                        .contentType("application/json")
                        .content("""
                                {
                                "userId":"user-123",
                                "serviceName":"Massage"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.status").value(true));

        ArgumentCaptor<UpdateServiceNameRequest> requestCaptor = ArgumentCaptor.forClass(UpdateServiceNameRequest.class);
        verify(providerService).updateServiceName(requestCaptor.capture());
        assertEquals("user-123", requestCaptor.getValue().getUserId());
        assertEquals("Massage", requestCaptor.getValue().getServiceName());
    }

    @Test
    @SneakyThrows
    void testThatPricePerChunkUpdate_returnsOk() {
        UpdatePricePerChunkResponse response = new UpdatePricePerChunkResponse();
        response.setStatus(true);
        when(providerService.updatePricePerChunk(any(UpdatePricePerChunkRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/userId/price-per-chunk")
                        .contentType("application/json")
                        .content("""
                                {
                                "userId":"user-123",
                                "price":125.50
                                }"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.status").value(true));

        ArgumentCaptor<UpdatePricePerChunkRequest> requestCaptor = ArgumentCaptor.forClass(UpdatePricePerChunkRequest.class);
        verify(providerService).updatePricePerChunk(requestCaptor.capture());
        assertEquals("user-123", requestCaptor.getValue().getUserId());
        assertEquals(new BigDecimal("125.50"), requestCaptor.getValue().getPrice());
    }

    @Test
    @SneakyThrows
    void testThatTimeChunkUpdate_returnsOk() {
        UpdateTimeChunkResponse response = new UpdateTimeChunkResponse();
        response.setStatus(true);
        when(providerService.updateTimeChunk(any(UpdateTimeChunkRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/userId/time-chunk")
                        .contentType("application/json")
                        .content("""
                                {
                                "userId":"user-123",
                                "durationInMinutes":30
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.status").value(true));

        ArgumentCaptor<UpdateTimeChunkRequest> requestCaptor = ArgumentCaptor.forClass(UpdateTimeChunkRequest.class);
        verify(providerService).updateTimeChunk(requestCaptor.capture());
        assertEquals("user-123", requestCaptor.getValue().getUserId());
        assertEquals(30, requestCaptor.getValue().getDurationInMinutes());
    }

    @Test
    @SneakyThrows
    void testThatWorkingTimeUpdate_returnsOk() {
        UpdateWorkingTimeResponse response = new UpdateWorkingTimeResponse();
        response.setStatus(true);
        when(providerService.updateWorkingTime(any(UpdateWorkingTimeRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/userId/working-time")
                        .contentType("application/json")
                        .content("""
                                {
                                "userId":"user-123","rangeStartMinute":600,"rangeEndMinute":1080
                                }"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.status").value(true));

        ArgumentCaptor<UpdateWorkingTimeRequest> requestCaptor = ArgumentCaptor.forClass(UpdateWorkingTimeRequest.class);
        verify(providerService).updateWorkingTime(requestCaptor.capture());
        assertEquals("user-123", requestCaptor.getValue().getUserId());
        assertEquals(600, requestCaptor.getValue().getRangeStartMinute());
        assertEquals(1080, requestCaptor.getValue().getRangeEndMinute());
    }
}