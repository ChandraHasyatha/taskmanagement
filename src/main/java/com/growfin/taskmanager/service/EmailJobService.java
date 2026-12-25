package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.EmailJobResponse;
import com.growfin.taskmanager.exception.BusinessRuleException;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.model.EmailJob;
import com.growfin.taskmanager.repository.EmailJobRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EmailJobService {
    private static final int BATCH_SIZE = 10;
    private static final int MAX_ATTEMPTS = 5;
    private final EmailJobRepository repository;

    public EmailJobService(EmailJobRepository repository) { this.repository = repository; }

    @Transactional
    public List<EmailJob> claimBatch(LocalDateTime now) {
        List<EmailJob> jobs = repository.findClaimable(now, PageRequest.of(0, BATCH_SIZE));
        jobs.forEach(job -> job.claim(now.plusMinutes(2)));
        return jobs;
    }

    @Transactional
    public void markDone(Integer id) {
        EmailJob job = find(id);
        job.markDone();
    }

    @Transactional
    public void markFailed(Integer id, String message, LocalDateTime now) {
        EmailJob job = find(id);
        if (job.getAttempts() < MAX_ATTEMPTS) {
            long seconds = 1L << (job.getAttempts() + 1);
            job.fail(message, now.plusSeconds(seconds));
        } else {
            job.fail(message, now);
        }
    }

    @Transactional(readOnly = true)
    public List<EmailJobResponse> list(String status) {
        return repository.findByStatusOrderByIdAsc(status.toUpperCase(java.util.Locale.ROOT),
                        PageRequest.of(0, 100)).stream().map(EmailJobResponse::from).toList();
    }

    @Transactional
    public void retryDead(Integer id) {
        EmailJob job = find(id);
        if (!"DEAD".equals(job.getStatus())) {
            throw new BusinessRuleException("Only DEAD jobs can be retried");
        }
        job.retryNow(LocalDateTime.now());
    }

    private EmailJob find(Integer id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Email job", id));
    }
}
