package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.EmailJobResponse;
import com.growfin.taskmanager.exception.BusinessRuleException;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.model.EmailJob;
import com.growfin.taskmanager.repository.EmailJobRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailJobServiceTest {
    private final EmailJobRepository repository = mock(EmailJobRepository.class);
    private final EmailJobService service = new EmailJobService(repository);

    @Test
    void claimsAtMostTenJobsAndSetsLease() {
        EmailJob job = job(1);
        when(repository.findClaimable(any(), eq(PageRequest.of(0, 10)))).thenReturn(List.of(job));
        LocalDateTime now = LocalDateTime.now();
        assertEquals(1, service.claimBatch(now).size());
        assertEquals("PROCESSING", job.getStatus());
        assertTrue(job.getLeaseUntil().isAfter(now));
    }

    @Test
    void marksDoneAndBacksOffExponentially() {
        EmailJob job = job(1);
        when(repository.findById(1)).thenReturn(Optional.of(job));
        LocalDateTime now = LocalDateTime.now();
        service.markFailed(1, "failed", now);
        assertEquals(1, job.getAttempts());
        assertEquals(now.plusSeconds(2), job.getNextAttemptAt());
        service.markDone(1);
        assertEquals("DONE", job.getStatus());
        assertNull(job.getLastError());
    }

    @Test
    void marksFifthFailureDeadAndContinuesRecordingFurtherFailure() {
        EmailJob job = job(2);
        for (int i = 0; i < 4; i++) job.fail("failure", LocalDateTime.now());
        when(repository.findById(2)).thenReturn(Optional.of(job));
        service.markFailed(2, "fifth", LocalDateTime.now());
        assertEquals("DEAD", job.getStatus());
        assertEquals(5, job.getAttempts());
        service.markFailed(2, "again", LocalDateTime.now());
        assertEquals(6, job.getAttempts());
    }

    @Test
    void listsStatusAndAllowsManualRetryOnlyForDeadJobs() {
        EmailJob dead = job(3);
        for (int i = 0; i < 5; i++) dead.fail("failure", LocalDateTime.now());
        when(repository.findByStatusOrderByIdAsc("DEAD", PageRequest.of(0, 100))).thenReturn(List.of(dead));
        List<EmailJobResponse> list = service.list("dead");
        assertEquals("DEAD", list.getFirst().status());
        EmailJobResponse details = list.getFirst();
        assertEquals(3, details.id());
        assertEquals("a@example.com", details.recipient());
        assertEquals("Hi", details.subject());
        assertEquals(5, details.attempts());
        assertNotNull(details.nextAttemptAt());
        assertEquals("failure", details.lastError());
        when(repository.findById(3)).thenReturn(Optional.of(dead));
        service.retryDead(3);
        assertEquals("PENDING", dead.getStatus());
        assertEquals(0, dead.getAttempts());
        EmailJob pending = job(4);
        when(repository.findById(4)).thenReturn(Optional.of(pending));
        assertThrows(BusinessRuleException.class, () -> service.retryDead(4));
    }

    @Test
    void unknownJobIsNotFoundForUpdates() {
        when(repository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.markDone(99));
        assertThrows(ResourceNotFoundException.class,
                () -> service.markFailed(99, "failure", LocalDateTime.now()));
        assertThrows(ResourceNotFoundException.class, () -> service.retryDead(99));
    }

    private EmailJob job(int id) {
        EmailJob job = new EmailJob(10, "a@example.com", "Hi", "Body");
        job.setId(id);
        return job;
    }
}
