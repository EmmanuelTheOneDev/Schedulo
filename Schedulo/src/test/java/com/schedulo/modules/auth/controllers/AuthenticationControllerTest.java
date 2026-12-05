package com.schedulo.modules.auth.controllers;

import com.schedulo.common.exceptions.GlobalExceptionHandler;
import com.schedulo.modules.auth.dtos.requests.LoginRequest;
import com.schedulo.modules.auth.dtos.requests.RegisterUserRequest;
import com.schedulo.modules.auth.dtos.responses.LoginResponse;
import com.schedulo.modules.auth.dtos.responses.RegisterUserResponse;
import com.schedulo.modules.auth.services.AuthenticationService;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;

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

class AuthenticationControllerTest {
    private AuthenticationService  authenticationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        authenticationService = mock(AuthenticationService.class);
        mockMvc = standaloneSetup(new AuthenticationController(authenticationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @SneakyThrows
    void testThatInvalidRegisterRequest_returnsBadRequest() {
        mockMvc.perform(post("/api/user/register")
                .contentType("application/json")
                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(authenticationService);
    }

    @Test
    @SneakyThrows
    void testThatRegisterRequestWithoutPhoneNumber_returnsBadRequest() {
        mockMvc.perform(post("/api/user/register")
                        .contentType("application/json")
                        .content("""
                                {
                                  "email":"test@example.com",
                                  "fullName":"Test User",
                                  "password":"password"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(authenticationService);
    }

    @Test
    @SneakyThrows
    void testThatInvalidLoginRequest_returnsBadRequest() {
        mockMvc.perform(post("/api/user/login")
                .contentType("application/json")
                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        verifyNoInteractions(authenticationService);
    }

    @Test
    @SneakyThrows
    void testThatValidRegisterRequest_returnsCreated() {
        RegisterUserResponse response = new RegisterUserResponse();
        response.setUserId("user-123");
        response.setFullName("Test User");
        when(authenticationService.register(any(RegisterUserRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/user/register")
                .contentType("application/json")
                .content("""
                        {
                        "email":"test@example.com",
                        "fullName":"Test User",
                        "phoneNumber":"+2348012345678",
                        "password":"password"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.userId").value("user-123"))
                .andExpect(jsonPath("$.data.fullName").value("Test User"));

        ArgumentCaptor<RegisterUserRequest> requestCaptor = ArgumentCaptor.forClass(RegisterUserRequest.class);
        verify(authenticationService).register(requestCaptor.capture());
        assertEquals("test@example.com", requestCaptor.getValue().getEmail());
        assertEquals("Test User", requestCaptor.getValue().getFullName());
        assertEquals("+2348012345678", requestCaptor.getValue().getPhoneNumber());
        assertEquals("password", requestCaptor.getValue().getPassword());
    }

    @Test
    @SneakyThrows
    void testThatValidLoginRequest_returnsOk() {
        LoginResponse response = new LoginResponse();
        response.setFullName("Test User");
        response.setStatus(true);
        when(authenticationService.login(any(LoginRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/user/login")
                .contentType("application/json")
                .content("""
                        {
                        "email":"test@example.com",
                        "password":"password"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.data.fullName").value("Test User"))
                .andExpect(jsonPath("$.data.status").value(true));

        ArgumentCaptor<LoginRequest> requestCaptor = ArgumentCaptor.forClass(LoginRequest.class);
        verify(authenticationService).login(requestCaptor.capture());
        assertEquals("test@example.com", requestCaptor.getValue().getEmail());
        assertEquals("password", requestCaptor.getValue().getPassword());
    }
}