package com.growfin.taskmanager.controller;
import tools.jackson.databind.ObjectMapper;
import com.growfin.taskmanager.dto.TaskRequest;
import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.dto.TaskPageResponse;
import com.growfin.taskmanager.dto.TaskStatusRequest;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.model.TaskStatus;
import com.growfin.taskmanager.service.TaskService;
import com.growfin.taskmanager.service.IdempotentTaskService;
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
import org.springframework.dao.DataIntegrityViolationException;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private IdempotentTaskService idempotentTaskService;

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
                .defaultRequest(get("/").header("Authorization", "Bearer test-token")
                        .header("Idempotency-Key", "11111111-1111-1111-1111-111111111111"))
                .build();
    }

    private TaskResponse sampleResponse() {
        return new TaskResponse(
                1,
                "Learn Java",
                "Practice Java",
                TaskStatus.TODO,
                1,
                null,
                null,
                null,
                null
        );
    }

    @Test
    void shouldCreateTask() throws Exception {
        TaskRequest request = new TaskRequest(
                "Learn Java",
                "Practice Java",
                TaskStatus.TODO,
                1,
                null,
                null
        );

        when(idempotentTaskService.create(any(), any(TaskRequest.class), eq(1)))
                .thenReturn(sampleResponse());

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Learn Java"));

        verify(idempotentTaskService).create(any(), any(TaskRequest.class), eq(1));
    }

    @Test
    void concurrentIdempotencyInsertReturnsWinnerTaskWhenUniqueConstraintLoses() throws Exception {
        TaskRequest request = new TaskRequest("Learn Java", "Practice Java", TaskStatus.TODO,
                999, null, null);
        when(idempotentTaskService.create(any(), any(TaskRequest.class), eq(1)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));
        when(idempotentTaskService.findExisting(any(), any(TaskRequest.class), eq(1)))
                .thenReturn(sampleResponse());
        mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void concurrentInsertWithoutExistingRecordRethrowsDatabaseError() throws Exception {
        TaskRequest request = new TaskRequest("Learn Java", "Practice Java", TaskStatus.TODO,
                1, null, null);
        when(idempotentTaskService.create(any(), any(TaskRequest.class), eq(1)))
                .thenThrow(new DataIntegrityViolationException("database failure"));
        when(idempotentTaskService.findExisting(any(), any(TaskRequest.class), eq(1)))
                .thenReturn(null);
        mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldGetTasksWithoutFilters() throws Exception {
        when(taskService.searchTaskPage(null, null, 1, 20, null))
                .thenReturn(new TaskPageResponse(List.of(sampleResponse()), null));

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].title").value("Learn Java"));

        verify(taskService).searchTaskPage(null, null, 1, 20, null);
    }

    @Test
    void shouldGetTasksByStatus() throws Exception {
        when(taskService.searchTaskPage(TaskStatus.TODO, null, 1, 20, null))
                .thenReturn(new TaskPageResponse(List.of(sampleResponse()), null));

        mockMvc.perform(get("/api/tasks")
                        .param("status", "TODO"))
                .andExpect(status().isOk());

        verify(taskService).searchTaskPage(TaskStatus.TODO, null, 1, 20, null);
    }

    @Test
    void shouldGetTasksByUserId() throws Exception {
        when(taskService.searchTaskPage(null, 1, 1, 20, null))
                .thenReturn(new TaskPageResponse(List.of(sampleResponse()), null));

        mockMvc.perform(get("/api/tasks")
                        .param("userId", "1"))
                .andExpect(status().isOk());

        verify(taskService).searchTaskPage(null, 1, 1, 20, null);
    }

    @Test
    void shouldGetTasksByUserIdAndStatus() throws Exception {
        when(taskService.searchTaskPage(TaskStatus.TODO, 1, 1, 20, null))
                .thenReturn(new TaskPageResponse(List.of(sampleResponse()), null));

        mockMvc.perform(get("/api/tasks")
                        .param("status", "TODO")
                        .param("userId", "1"))
                .andExpect(status().isOk());

        verify(taskService).searchTaskPage(TaskStatus.TODO, 1, 1, 20, null);
    }

    @Test
    void shouldGetTaskById() throws Exception {
        when(taskService.getTaskById(1, 1)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void shouldUpdateTask() throws Exception {
        TaskRequest request = new TaskRequest(
                "Updated title",
                "Updated description",
                TaskStatus.TODO,
                1,
                null,
                null
        );

        TaskResponse response = new TaskResponse(
                1, "Updated title", "Updated description",
                TaskStatus.TODO, 1, null, null, null, null
        );

        when(taskService.updateTask(eq(1), any(TaskRequest.class), eq(1)))
                .thenReturn(response);

        mockMvc.perform(put("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"));
    }

    @Test
    void shouldUpdateTaskStatus() throws Exception {
        TaskStatusRequest request =
                new TaskStatusRequest(TaskStatus.DONE);

        TaskResponse response = new TaskResponse(
                1, "Learn Java", "Practice Java",
                TaskStatus.DONE, 1, null, null, null, null
        );

        when(taskService.updateTaskStatus(1, TaskStatus.DONE, 1))
                .thenReturn(response);

        mockMvc.perform(patch("/api/tasks/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void shouldDeleteTask() throws Exception {
        doNothing().when(taskService).deleteTask(1, 1);

        mockMvc.perform(delete("/api/tasks/1"))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(1, 1);
    }

    @Test
    void shouldReturn400WhenTaskTitleIsBlank() throws Exception {
        TaskRequest request = new TaskRequest(
                "",
                "Description",
                TaskStatus.TODO,
                1,
                null,
                null
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(idempotentTaskService, never()).create(any(), any(), anyInt());
    }

    @Test
    void shouldReturn400WhenUserIdIsMissing() throws Exception {
        TaskRequest request = new TaskRequest(
                "Learn Java",
                "Description",
                TaskStatus.TODO,
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(taskService, never()).createTask(any());
    }

    @Test
    void shouldReturn404WhenTaskDoesNotExist() throws Exception {
        when(taskService.getTaskById(999, 1))
                .thenThrow(new ResourceNotFoundException("Task", 999));

        mockMvc.perform(get("/api/tasks/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void shouldReturn400WhenStatusQueryParameterIsInvalid() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("status", "INVALID_STATUS"))
                .andExpect(status().isBadRequest());
    }
}
