package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.MockEmailRequest;
import com.growfin.taskmanager.model.EmailJob;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class EmailJobWorker {
    private final EmailJobService jobs;
    private final FakeEmailProvider provider;

    public EmailJobWorker(EmailJobService jobs, FakeEmailProvider provider) {
        this.jobs = jobs;
        this.provider = provider;
    }

    @Scheduled(fixedDelayString = "${email.worker.fixed-delay-ms:1000}")
    public void processBatch() {
        for (EmailJob job : jobs.claimBatch(LocalDateTime.now())) {
            process(job);
        }
    }

    public void process(EmailJob job) {
        MockEmailRequest email = new MockEmailRequest(job.getRecipient(), job.getSubject(), job.getBody());
        FakeEmailProvider.Result result = provider.send(job.getId().toString(), email);
        if (result.failed()) jobs.markFailed(job.getId(), "Fake email provider returned failure", LocalDateTime.now());
        else jobs.markDone(job.getId());
    }
}
