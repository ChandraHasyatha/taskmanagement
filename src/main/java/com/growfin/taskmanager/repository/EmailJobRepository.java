package com.growfin.taskmanager.repository;

import com.growfin.taskmanager.model.EmailJob;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface EmailJobRepository extends JpaRepository<EmailJob, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from EmailJob j where (j.status = 'PENDING' and j.nextAttemptAt <= :now) "
            + "or (j.status = 'PROCESSING' and j.leaseUntil <= :now) order by j.id")
    List<EmailJob> findClaimable(@Param("now") LocalDateTime now, Pageable pageable);

    List<EmailJob> findByStatusOrderByIdAsc(String status, Pageable pageable);

    List<EmailJob> findByTaskId(Integer taskId);
}
