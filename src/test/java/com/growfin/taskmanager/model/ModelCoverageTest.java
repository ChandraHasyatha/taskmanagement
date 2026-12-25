package com.growfin.taskmanager.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ModelCoverageTest {

    @Test
    void shouldCoverEmailJobGetters() {
        EmailJob emailJob = new EmailJob(
                10,
                "test@example.com",
                "Test subject",
                "Test body"
        );

        assertEquals(10, emailJob.getTaskId());
        assertNull(emailJob.getCreatedAt());
    }

    @Test
    void shouldCoverIdempotencyRecordGetter() {
        UUID requestKey = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();

        IdempotencyRecord record = new IdempotencyRecord(
                requestKey,
                1,
                "test-hash",
                10,
                createdAt
        );

        assertEquals(requestKey, record.getRequestKey());
    }
}