package com.growfin.taskmanager.controller;

import com.growfin.taskmanager.dto.*;
import com.growfin.taskmanager.model.TaskStatus;
import com.growfin.taskmanager.service.TaskService;
import com.growfin.taskmanager.service.IdempotentTaskService;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.UUID;
import com.growfin.taskmanager.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;
    private final IdempotentTaskService idempotentTaskService;

    public TaskController(TaskService taskService, IdempotentTaskService idempotentTaskService) {
        this.taskService = taskService;
        this.idempotentTaskService = idempotentTaskService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody TaskRequest request,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(idempotentTaskService.create(idempotencyKey, request, user.userId()));
        } catch (DataIntegrityViolationException exception) {
            TaskResponse existing = idempotentTaskService.findExisting(
                    idempotencyKey, request, user.userId());
            if (existing == null) throw exception;
            return ResponseEntity.status(HttpStatus.CREATED).body(existing);
        }
    }

    // Get all tasks or search using optional filters
    @GetMapping
    public ResponseEntity<TaskPageResponse> getTasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) Integer userId,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) Integer after,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        return ResponseEntity.ok(taskService.searchTaskPage(status, userId, user.userId(), limit, after));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getTaskById(@PathVariable Integer id,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        return ResponseEntity.ok(taskService.getTaskById(id, user.userId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Integer id,
            @Valid @RequestBody TaskRequest request,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        return ResponseEntity.ok(taskService.updateTask(id, request, user.userId()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TaskResponse> updateTaskStatus(
            @PathVariable Integer id,
            @Valid @RequestBody TaskStatusRequest request,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        return ResponseEntity.ok(taskService.updateTaskStatus(id, request.status(), user.userId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Integer id,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        taskService.deleteTask(id, user.userId());
        return ResponseEntity.noContent().build();
    }
}

