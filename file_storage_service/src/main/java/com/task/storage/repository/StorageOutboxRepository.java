package com.task.storage.repository;

import com.task.storage.entity.StorageOutboxMessage;
import com.task.storage.entity.StorageOutboxStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface StorageOutboxRepository
        extends JpaRepository<StorageOutboxMessage, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT m FROM StorageOutboxMessage m
        WHERE
            (m.status = :newStatus AND m.nextAttemptAt <= :now)
            OR
            (m.status = :processingStatus AND m.lockedUntil <= :now)
        ORDER BY m.createdAt
        """)
    List<StorageOutboxMessage> findReady(
            @Param("newStatus") StorageOutboxStatus newStatus,
            @Param("processingStatus") StorageOutboxStatus processingStatus,
            @Param("now") Instant now,
            Pageable pageable
    );
}