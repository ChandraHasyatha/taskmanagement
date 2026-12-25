package com.growfin.taskmanager.controller;

import tools.jackson.databind.ObjectMapper;
import com.growfin.taskmanager.dto.UserRequest;
import com.growfin.taskmanager.dto.UserResponse;
import com.growfin.taskmanager.exception.GlobalExceptionHandler;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.service.UserService;
import com.growfin.taskmanager.security.JwtService;
import com.growfin.taskmanager.security.AuthenticatedUser;
import com.growfin.taskmanager.security.TokenBucketRateLimiter;
import com.growfin.taskmanager.security.RateLimitDecision;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.junit.jupiter.api.BeforeEach;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private TokenBucketRateLimiter limiter;

    @BeforeEach
    void configureAuthenticatedRequests() {
        when(jwtService.validate("test-token")).thenReturn(new AuthenticatedUser(1, false));
        when(limiter.consume(anyString())).thenReturn(new RateLimitDecision(true, 120, 119, 0));
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .addFilters(new com.growfin.taskmanager.security.JwtAuthenticationFilter(jwtService, limiter))
                .defaultRequest(get("/").header("Authorization", "Bearer test-token"))
                .build();
    }

    @Test
    void shouldCreateUser() throws Exception {
        UserRequest request =
                new UserRequest("Arun", "arun@example.com");

        UserResponse response =
                new UserResponse(1, "Arun", "arun@example.com", null, null);

        when(userService.createUser(any(UserRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Arun"))
                .andExpect(jsonPath("$.email").value("arun@example.com"));

        verify(userService).createUser(any(UserRequest.class));
    }

    @Test
    void shouldGetAllUsers() throws Exception {
        when(userService.getUserById(1)).thenReturn(
                new UserResponse(1, "Arun", "arun@example.com", null, null));
        when(userService.getAllUsers()).thenReturn(
                List.of(
                        new UserResponse(
                                1, "Arun", "arun@example.com", null, null
                        )
                )
        );

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Arun"));
    }

    @Test
    void shouldGetUserById() throws Exception {
        when(userService.getUserById(1)).thenReturn(
                new UserResponse(
                        1, "Arun", "arun@example.com", null, null
                )
        );

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void shouldUpdateUser() throws Exception {
        UserRequest request =
                new UserRequest("Arun Kumar", "arun@example.com");

        when(userService.updateUser(eq(1), any(UserRequest.class)))
                .thenReturn(
                        new UserResponse(
                                1, "Arun Kumar",
                                "arun@example.com", null, null
                        )
                );

        mockMvc.perform(put("/api/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Arun Kumar"));
    }

    @Test
    void shouldDeleteUser() throws Exception {
        doNothing().when(userService).deleteUser(1);

        mockMvc.perform(delete("/api/users/1"))
                .andExpect(status().isNoContent());

        verify(userService).deleteUser(1);
    }

    @Test
    void shouldReturn400WhenNameIsBlank() throws Exception {
        UserRequest request =
                new UserRequest("", "arun@example.com");

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).createUser(any());
    }

    @Test
    void shouldReturn400WhenEmailIsInvalid() throws Exception {
        UserRequest request =
                new UserRequest("Arun", "invalid-email");

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).createUser(any());
    }

    @Test
    void shouldReturn404WhenUserDoesNotExist() throws Exception {
        when(userService.getUserById(999))
                .thenThrow(new ResourceNotFoundException("User", 999));

        mockMvc.perform(get("/api/users/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
