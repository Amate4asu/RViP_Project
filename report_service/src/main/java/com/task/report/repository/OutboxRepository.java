package com.task.report.repository;

import com.task.report.entity.OutboxMessage;
import com.task.report.entity.OutboxStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository
        extends JpaRepository<OutboxMessage, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o FROM OutboxMessage o
        WHERE
            (o.status = :newStatus AND o.nextAttemptAt <= :now)
            OR
            (o.status = :processingStatus AND o.lockedUntil <= :now)
        ORDER BY o.createdAt
        """)
    List<OutboxMessage> findReadyMessages(
            @Param("newStatus") OutboxStatus newStatus,
            @Param("processingStatus") OutboxStatus processingStatus,
            @Param("now") Instant now,
            Pageable pageable
    );
}