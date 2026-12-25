package com.growfin.taskmanager.controller;

import com.growfin.taskmanager.dto.RegisterRequest;
import com.growfin.taskmanager.dto.TokenResponse;
import com.growfin.taskmanager.security.JwtService;
import com.growfin.taskmanager.security.TokenBucketRateLimiter;
import com.growfin.taskmanager.service.AuthService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.BeforeEach;
import com.growfin.taskmanager.security.RateLimitDecision;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
class AuthControllerTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @MockitoBean private AuthService authService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private TokenBucketRateLimiter limiter;

    @BeforeEach
    void allowAuthRequests() {
        when(limiter.consume(anyString())).thenReturn(new RateLimitDecision(true, 2, 1, 0));
    }

    @Test
    void registersAndLogsIn() throws Exception {
        TokenResponse token = new TokenResponse(1, "signed", "Bearer", 900);
        when(authService.register(any(RegisterRequest.class))).thenReturn(token);
        when(authService.login("a@example.com", "long-password-123")).thenReturn(token);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new RegisterRequest(
                                "A", "a@example.com", "long-password-123"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.userId").value(1));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.com\",\"password\":\"long-password-123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").value("signed"));
    }

    @Test
    void rejectsInvalidRegistrationRequest() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"A\",\"email\":\"bad\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(authService);
    }
}
