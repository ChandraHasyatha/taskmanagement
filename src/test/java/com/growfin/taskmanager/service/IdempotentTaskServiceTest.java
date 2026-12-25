package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.TaskRequest;
import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.exception.IdempotencyPayloadMismatchException;
import com.growfin.taskmanager.model.IdempotencyRecord;
import com.growfin.taskmanager.model.TaskStatus;
import com.growfin.taskmanager.model.User;
import com.growfin.taskmanager.repository.IdempotencyRepository;
import com.growfin.taskmanager.repository.EmailJobRepository;
import com.growfin.taskmanager.repository.UserRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class IdempotentTaskServiceTest {

    private final IdempotencyRepository keys =
            mock(IdempotencyRepository.class);
    private final TaskService tasks = mock(TaskService.class);
    private final EmailJobRepository jobs =
            mock(EmailJobRepository.class);
    private final UserRepository users =
            mock(UserRepository.class);

    private final IdempotentTaskService service =
            new IdempotentTaskService(
                    keys, tasks, new ObjectMapper(), jobs, users
            );

    private final UUID key =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final TaskRequest request =
            new TaskRequest("A", "B", TaskStatus.TODO, 1, null, null);

    private final TaskResponse response =
            new TaskResponse(
                    4, "A", "B", TaskStatus.TODO,
                    1, null, null, null, null
            );

    @Test
    void createsTaskAndStoresItsRequestFingerprint() {
        when(users.findByIdForUpdate(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(keys.findById(key)).thenReturn(Optional.empty());
        when(users.findById(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(tasks.createTaskForUser(request, 1)).thenReturn(response);

        assertEquals(response, service.create(key, request, 1));
        verify(keys).saveAndFlush(any(IdempotencyRecord.class));
    }

    @Test
    void createsEmailBodyFromTitleWhenTaskDescriptionIsMissing() {
        TaskRequest withoutDescription =
                new TaskRequest("A", null, TaskStatus.TODO, 1, null, null);
        TaskResponse withoutBody =
                new TaskResponse(
                        5, "A", null, TaskStatus.TODO,
                        1, null, null, null, null
                );

        when(users.findByIdForUpdate(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(keys.findById(key)).thenReturn(Optional.empty());
        when(users.findById(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(tasks.createTaskForUser(withoutDescription, 1))
                .thenReturn(withoutBody);

        assertEquals(
                withoutBody,
                service.create(key, withoutDescription, 1)
        );
        verify(jobs).save(argThat(job -> "A".equals(job.getBody())));
    }

    @Test
    void authenticatedUserMustExistBeforeTaskCreation() {
        when(users.findByIdForUpdate(1)).thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.create(key, request, 1)
        );

        verify(keys, never()).findById(any());
        verify(tasks, never()).createTaskForUser(request, 1);
        verify(jobs, never()).save(any());
    }

    @Test
    void authenticatedUserMustStillExistWhenEmailOutboxIsCreated() {
        when(users.findByIdForUpdate(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(keys.findById(key)).thenReturn(Optional.empty());
        when(tasks.createTaskForUser(request, 1)).thenReturn(response);
        when(users.findById(1)).thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.create(key, request, 1)
        );
        verify(jobs, never()).save(any());
    }

    @Test
    void returnsPriorResultForSameKeyAndBody() {
        when(users.findByIdForUpdate(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(keys.findById(key)).thenReturn(
                Optional.empty(),
                Optional.of(record(hash(request), LocalDateTime.now()))
        );
        when(users.findById(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(tasks.createTaskForUser(request, 1)).thenReturn(response);
        when(tasks.getTaskById(4, 1)).thenReturn(response);

        assertEquals(4, service.create(key, request, 1).id());
        assertEquals(4, service.create(key, request, 1).id());
        verify(tasks, times(1)).createTaskForUser(request, 1);
    }

    @Test
    void rejectsDifferentPayloadOrUserForExistingKey() {
        when(users.findByIdForUpdate(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(users.findByIdForUpdate(2))
                .thenReturn(Optional.of(new User("B", "b@example.com")));
        when(keys.findById(key)).thenReturn(
                Optional.of(record(hash(request), LocalDateTime.now()))
        );

        TaskRequest different =
                new TaskRequest("Different", "B", TaskStatus.TODO, 1, null, null);

        assertThrows(
                IdempotencyPayloadMismatchException.class,
                () -> service.create(key, different, 1)
        );
        assertThrows(
                IdempotencyPayloadMismatchException.class,
                () -> service.create(key, request, 2)
        );
    }

    @Test
    void expiredKeyIsRemovedAndCanBeUsedAgain() {
        when(users.findByIdForUpdate(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(keys.findById(key)).thenReturn(
                Optional.of(record(
                        hash(request),
                        LocalDateTime.now().minusHours(25)
                )),
                Optional.empty()
        );
        when(users.findById(1))
                .thenReturn(Optional.of(new User("A", "a@example.com")));
        when(tasks.createTaskForUser(request, 1)).thenReturn(response);

        assertEquals(response, service.create(key, request, 1));
        verify(keys).delete(any(IdempotencyRecord.class));
        verify(keys).saveAndFlush(any(IdempotencyRecord.class));
    }

    @Test
    void missingCreationTimeIsTreatedAsCurrentAndFingerprintErrorsAreWrapped() {
        when(keys.findById(key)).thenReturn(
                Optional.of(record(hash(request), null))
        );
        when(tasks.getTaskById(4, 1)).thenReturn(response);

        assertEquals(response, service.findExisting(key, request, 1));

        ObjectMapper broken = mock(ObjectMapper.class);
        when(broken.writeValueAsBytes(any()))
                .thenThrow(new RuntimeException("no mapper"));

        IdempotentTaskService brokenService =
                new IdempotentTaskService(keys, tasks, broken, jobs, users);

        assertThrows(
                IllegalStateException.class,
                () -> brokenService.findExisting(key, request, 1)
        );
    }

    @Test
    void cleanupDeletesExpiredRecords() {
        service.cleanupExpiredKeys();
        verify(keys).deleteByCreatedAtBefore(any(LocalDateTime.class));
    }

    private String hash(TaskRequest body) {
        try {
            return java.util.HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256")
                            .digest(new ObjectMapper().writeValueAsBytes(body))
            );
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private IdempotencyRecord record(
            String fingerprint,
            LocalDateTime createdAt
    ) {
        return new IdempotencyRecord(key, 1, fingerprint, 4, createdAt);
    }
}
