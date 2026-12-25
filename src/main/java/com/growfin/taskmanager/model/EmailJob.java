package com.growfin.taskmanager.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "email_jobs", indexes = {
        @Index(name = "idx_email_job_status_due", columnList = "status,next_attempt_at,id")
})
public class EmailJob {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(name = "task_id", nullable = false)
    private Integer taskId;
    @Column(nullable = false, length = 255) private String recipient;
    @Column(nullable = false, length = 200) private String subject;
    @Column(nullable = false, length = 2000) private String body;
    @Column(nullable = false, length = 20) private String status;
    @Column(nullable = false) private int attempts;
    @Column(name = "next_attempt_at", nullable = false) private LocalDateTime nextAttemptAt;
    @Column(name = "lease_until") private LocalDateTime leaseUntil;
    @Column(name = "last_error", length = 1000) private String lastError;
    @CreationTimestamp @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected EmailJob() { }

    public EmailJob(Integer taskId, String recipient, String subject, String body) {
        this.taskId = taskId;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.status = "PENDING";
        this.attempts = 0;
        this.nextAttemptAt = LocalDateTime.now();
    }

    public Integer getId() { return id; }
    public Integer getTaskId() { return taskId; }
    public String getRecipient() { return recipient; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public String getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public LocalDateTime getNextAttemptAt() { return nextAttemptAt; }
    public LocalDateTime getLeaseUntil() { return leaseUntil; }
    public String getLastError() { return lastError; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setId(Integer id) { this.id = id; }
    public void claim(LocalDateTime leaseEnd) { status = "PROCESSING"; leaseUntil = leaseEnd; }
    public void markDone() { status = "DONE"; leaseUntil = null; lastError = null; }
    public void fail(String error, LocalDateTime retryAt) {
        attempts++;
        lastError = error;
        leaseUntil = null;
        if (attempts >= 5) status = "DEAD";
        else { status = "PENDING"; nextAttemptAt = retryAt; }
    }
    public void retryNow(LocalDateTime now) {
        status = "PENDING"; attempts = 0; nextAttemptAt = now; leaseUntil = null; lastError = null;
    }
}
