package com.growfin.taskmanager.dto;

import com.growfin.taskmanager.model.EmailJob;
import java.time.LocalDateTime;

public record EmailJobResponse(Integer id, String recipient, String subject, String status,
                               int attempts, LocalDateTime nextAttemptAt, String lastError) {
    public static EmailJobResponse from(EmailJob job) {
        return new EmailJobResponse(job.getId(), job.getRecipient(), job.getSubject(),
                job.getStatus(), job.getAttempts(), job.getNextAttemptAt(), job.getLastError());
    }
}
