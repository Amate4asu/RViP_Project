package com.task.storage.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "storage_outbox")
public class StorageOutboxMessage {

    @Id
    private UUID id;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "saga_id", nullable = false)
    private UUID sagaId;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StorageOutboxStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error")
    private String lastError;

    protected StorageOutboxMessage() {
    }

    public StorageOutboxMessage(
            String eventType,
            UUID sagaId,
            String fileName
    ) {
        this.id = UUID.randomUUID();
        this.eventType = eventType;
        this.sagaId = sagaId;
        this.fileName = fileName;
        this.status = StorageOutboxStatus.NEW;
        this.attempts = 0;
        this.createdAt = Instant.now();
        this.nextAttemptAt = this.createdAt;
    }

    public void markProcessing(Instant lockedUntil) {
        this.status = StorageOutboxStatus.PROCESSING;
        this.lockedUntil = lockedUntil;
        this.attempts++;
    }

    public void markPublished() {
        this.status = StorageOutboxStatus.SENT;
        this.publishedAt = Instant.now();
        this.lockedUntil = null;
        this.lastError = null;
    }

    public void markFailed(String error, Instant nextAttemptAt) {
        this.status = StorageOutboxStatus.NEW;
        this.lockedUntil = null;
        this.nextAttemptAt = nextAttemptAt;
        this.lastError = error;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSagaId() {
        return sagaId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getFileName() {
        return fileName;
    }

    public int getAttempts() {
        return attempts;
    }
}
