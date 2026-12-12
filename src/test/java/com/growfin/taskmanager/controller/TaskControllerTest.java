
package com.growfin.taskmanager.controller;

import tools.jackson.databind.ObjectMapper;
import com.growfin.taskmanager.dto.TaskRequest;
import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.dto.TaskStatusRequest;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.model.TaskStatus;
import com.growfin.taskmanager.service.TaskService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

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

        when(taskService.createTask(any(TaskRequest.class)))
                .thenReturn(sampleResponse());

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Learn Java"));

        verify(taskService).createTask(any(TaskRequest.class));
    }

    @Test
    void shouldGetTasksWithoutFilters() throws Exception {
        when(taskService.searchTasks(null, null, "id", "asc"))
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Learn Java"));

        verify(taskService).searchTasks(null, null, "id", "asc");
    }

    @Test
    void shouldGetTasksByStatus() throws Exception {
        when(taskService.searchTasks(TaskStatus.TODO, null, "id", "asc"))
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tasks")
                        .param("status", "TODO"))
                .andExpect(status().isOk());

        verify(taskService).searchTasks(TaskStatus.TODO, null, "id", "asc");
    }

    @Test
    void shouldGetTasksByUserId() throws Exception {
        when(taskService.searchTasks(null, 1, "id", "asc"))
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tasks")
                        .param("userId", "1"))
                .andExpect(status().isOk());

        verify(taskService).searchTasks(null, 1, "id", "asc");
    }

    @Test
    void shouldGetTasksByUserIdAndStatus() throws Exception {
        when(taskService.searchTasks(TaskStatus.TODO, 1, "id", "asc"))
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tasks")
                        .param("status", "TODO")
                        .param("userId", "1"))
                .andExpect(status().isOk());

        verify(taskService).searchTasks(TaskStatus.TODO, 1, "id", "asc");
    }

    @Test
    void shouldGetTasksWithCustomSorting() throws Exception {
        when(taskService.searchTasks(null, null, "title", "desc"))
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tasks")
                        .param("sortBy", "title")
                        .param("direction", "desc"))
                .andExpect(status().isOk());

        verify(taskService).searchTasks(null, null, "title", "desc");
    }

    @Test
    void shouldGetTaskById() throws Exception {
        when(taskService.getTaskById(1))
                .thenReturn(sampleResponse());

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

        when(taskService.updateTask(eq(1), any(TaskRequest.class)))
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

        when(taskService.updateTaskStatus(1, TaskStatus.DONE))
                .thenReturn(response);

        mockMvc.perform(patch("/api/tasks/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void shouldDeleteTask() throws Exception {
        doNothing().when(taskService).deleteTask(1);

        mockMvc.perform(delete("/api/tasks/1"))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(1);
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

        verify(taskService, never()).createTask(any());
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
        when(taskService.getTaskById(999))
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
