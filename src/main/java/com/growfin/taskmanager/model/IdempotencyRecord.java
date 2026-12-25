package com.growfin.taskmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "task_idempotency")
public class IdempotencyRecord {
    @Id
    @Column(name = "request_key", length = 36, nullable = false, updatable = false)
    private UUID requestKey;

    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "task_id", nullable = false)
    private Integer taskId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected IdempotencyRecord() {
    }

    public IdempotencyRecord(UUID requestKey, Integer userId, String requestHash, Integer taskId) {
        this.requestKey = requestKey;
        this.userId = userId;
        this.requestHash = requestHash;
        this.taskId = taskId;
    }

    public IdempotencyRecord(UUID requestKey, Integer userId, String requestHash,
                             Integer taskId, LocalDateTime createdAt) {
        this(requestKey, userId, requestHash, taskId);
        this.createdAt = createdAt;
    }

    public UUID getRequestKey() { return requestKey; }
    public Integer getUserId() { return userId; }
    public String getRequestHash() { return requestHash; }
    public Integer getTaskId() { return taskId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
