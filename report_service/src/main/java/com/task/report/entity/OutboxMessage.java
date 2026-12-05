
package com.task.report.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_messages")
public class OutboxMessage {

    @Id
    private UUID id;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "payload", nullable = false, columnDefinition = "bytea")
    private byte[] payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxStatus status;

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

    @Column(name = "saga_id")
    private UUID sagaId;

    protected OutboxMessage() {
    }

    public OutboxMessage(
            String fileName,
            String contentType,
            byte[] payload,
            UUID sagaId
    ) {
        this.id = UUID.randomUUID();
        this.fileName = fileName;
        this.contentType = contentType;
        this.payload = payload;
        this.status = OutboxStatus.NEW;
        this.attempts = 0;
        this.createdAt = Instant.now();
        this.nextAttemptAt = Instant.now();
        this.sagaId = sagaId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSagaId() {
        return sagaId;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public String getLastError() {
        return lastError;
    }

    public void markProcessing(Instant lockedUntil) {
        this.status = OutboxStatus.PROCESSING;
        this.lockedUntil = lockedUntil;
        this.attempts++;
    }

    public void markPublished() {
        this.status = OutboxStatus.SENT;
        this.publishedAt = Instant.now();
        this.lockedUntil = null;
        this.lastError = null;
    }

    public void markFailed(
            String error,
            Instant nextAttemptAt
    ) {
        this.status = OutboxStatus.NEW;
        this.lockedUntil = null;
        this.nextAttemptAt = nextAttemptAt;
        this.lastError = error;
    }
}
