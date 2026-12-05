package com.task.report.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_sagas")
public class ReportSaga {

    @Id
    private UUID id;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SagaStatus status;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ReportSaga() {
    }

    public ReportSaga(String fileName) {
        this.id = UUID.randomUUID();
        this.fileName = fileName;
        this.status = SagaStatus.STARTED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void markUploadRequested() {
        this.status = SagaStatus.UPLOAD_REQUESTED;
        touch();
    }

    public void markFileStored() {
        this.status = SagaStatus.FILE_STORED;
        touch();
    }

    public void markCompleted() {
        this.status = SagaStatus.COMPLETED;
        touch();
    }

    public void markCompensating(String reason) {
        this.status = SagaStatus.COMPENSATING;
        this.lastError = reason;
        touch();
    }

    public void markCompensated() {
        this.status = SagaStatus.COMPENSATED;
        touch();
    }

    public void markFailed(String reason) {
        this.status = SagaStatus.FAILED;
        this.lastError = reason;
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public SagaStatus getStatus() {
        return status;
    }

    public String getLastError() {
        return lastError;
    }
}