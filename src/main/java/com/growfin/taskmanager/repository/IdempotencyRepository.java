package com.growfin.taskmanager.repository;

import com.growfin.taskmanager.model.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.UUID;

public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord, UUID> {
    long deleteByCreatedAtBefore(LocalDateTime cutoff);
}
