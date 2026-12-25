package com.growfin.taskmanager.service;

import com.growfin.taskmanager.model.EmailJob;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;

class EmailJobWorkerTest {
    @Test
    void processesClaimedJobsAndMarksSuccessOrFailure() {
        EmailJobService jobs = mock(EmailJobService.class);
        EmailJob success = job(1);
        EmailJob failed = job(2);
        when(jobs.claimBatch(any())).thenReturn(List.of(success, failed));
        FakeEmailProvider provider = mock(FakeEmailProvider.class);
        when(provider.send(eq("1"), any())).thenReturn(new FakeEmailProvider.Result(false, false));
        when(provider.send(eq("2"), any())).thenReturn(new FakeEmailProvider.Result(false, true));
        new EmailJobWorker(jobs, provider).processBatch();
        verify(jobs).markDone(1);
        verify(jobs).markFailed(eq(2), anyString(), any());
    }

    @Test
    void emptyBatchDoesNothing() {
        EmailJobService jobs = mock(EmailJobService.class);
        when(jobs.claimBatch(any())).thenReturn(List.of());
        FakeEmailProvider provider = mock(FakeEmailProvider.class);
        new EmailJobWorker(jobs, provider).processBatch();
        verifyNoInteractions(provider);
    }

    private EmailJob job(int id) {
        EmailJob job = new EmailJob(10, "a@example.com", "subject", "body");
        job.setId(id);
        job.claim(LocalDateTime.now().plusMinutes(2));
        return job;
    }
}
