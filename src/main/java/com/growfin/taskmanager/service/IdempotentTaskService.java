
package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.TaskRequest;
import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.exception.IdempotencyPayloadMismatchException;
import com.growfin.taskmanager.model.IdempotencyRecord;
import com.growfin.taskmanager.model.EmailJob;
import com.growfin.taskmanager.repository.IdempotencyRepository;
import com.growfin.taskmanager.repository.EmailJobRepository;
import com.growfin.taskmanager.repository.UserRepository;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class IdempotentTaskService {

    private static final long RETENTION_HOURS = 24;

    private final IdempotencyRepository idempotencyRepository;
    private final TaskService taskService;
    private final ObjectMapper objectMapper;
    private final EmailJobRepository emailJobRepository;
    private final UserRepository userRepository;

    public IdempotentTaskService(
            IdempotencyRepository idempotencyRepository,
            TaskService taskService,
            ObjectMapper objectMapper,
            EmailJobRepository emailJobRepository,
            UserRepository userRepository) {

        this.idempotencyRepository = idempotencyRepository;
        this.taskService = taskService;
        this.objectMapper = objectMapper;
        this.emailJobRepository = emailJobRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TaskResponse create(
            UUID key,
            TaskRequest request,
            Integer authenticatedUserId) {

        // Lock the user row to serialize concurrent requests.
        userRepository.findByIdForUpdate(authenticatedUserId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Authenticated user disappeared"));

        String hash = hash(request);

        // Check whether this key was already processed.
        TaskResponse existing =
                findExisting(key, hash, authenticatedUserId);

        if (existing != null) {
            return existing;
        }

        // Create task.
        TaskResponse created =
                taskService.createTaskForUser(request, authenticatedUserId);

        // Get recipient email.
        String recipient = userRepository.findById(authenticatedUserId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Authenticated user disappeared"))
                .getEmail();

        // Create email job.
        emailJobRepository.save(
                new EmailJob(
                        created.id(),
                        recipient,
                        "Task created: " + created.title(),
                        created.description() == null
                                ? created.title()
                                : created.description()
                )
        );

        // Save idempotency record.
        idempotencyRepository.saveAndFlush(
                new IdempotencyRecord(
                        key,
                        authenticatedUserId,
                        hash,
                        created.id()
                )
        );

        return created;
    }

    @Transactional
    public TaskResponse findExisting(
            UUID key,
            TaskRequest request,
            Integer authenticatedUserId) {

        return findExisting(key, hash(request), authenticatedUserId);
    }

    @Scheduled(
            fixedDelayString =
                    "${idempotency.cleanup-delay-ms:3600000}")
    @Transactional
    public void cleanupExpiredKeys() {

        idempotencyRepository.deleteByCreatedAtBefore(
                LocalDateTime.now().minusHours(RETENTION_HOURS));
    }

    private TaskResponse findExisting(
            UUID key,
            String hash,
            Integer authenticatedUserId) {

        IdempotencyRecord existing =
                idempotencyRepository.findById(key).orElse(null);

        if (existing == null) {
            return null;
        }

        if (existing.getCreatedAt() != null
                && existing.getCreatedAt().isBefore(
                LocalDateTime.now().minusHours(RETENTION_HOURS))) {

            idempotencyRepository.delete(existing);
            return null;
        }

        if (!existing.getUserId().equals(authenticatedUserId)
                || !MessageDigest.isEqual(
                existing.getRequestHash().getBytes(StandardCharsets.US_ASCII),
                hash.getBytes(StandardCharsets.US_ASCII))) {

            throw new IdempotencyPayloadMismatchException();
        }

        return taskService.getTaskById(
                existing.getTaskId(), authenticatedUserId);
    }

    private String hash(TaskRequest request) {

        try {
            byte[] body = objectMapper.writeValueAsBytes(request);

            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(body));

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not fingerprint task request", exception);
        }
    }
}
