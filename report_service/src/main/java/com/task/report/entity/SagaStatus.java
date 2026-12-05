package com.task.report.entity;

public enum SagaStatus {
    STARTED,
    UPLOAD_REQUESTED,
    FILE_STORED,
    COMPLETED,
    COMPENSATING,
    COMPENSATED,
    FAILED
}