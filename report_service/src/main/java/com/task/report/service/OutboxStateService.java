package com.task.report.service;

import com.task.report.entity.OutboxMessage;
import com.task.report.repository.OutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class OutboxStateService {

    private final OutboxRepository repository;

    public OutboxStateService(OutboxRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void markPublished(UUID id) {
        OutboxMessage message = repository.findById(id)
                .orElseThrow();

        message.markPublished();
    }

    @Transactional
    public void markFailed(UUID id, String error, int attempts) {
        OutboxMessage message = repository.findById(id)
                .orElseThrow();

        long delaySeconds = Math.min(
                5L * (1L << Math.min(attempts - 1, 6)),
                300L
        );

        message.markFailed(
                error,
                Instant.now().plusSeconds(delaySeconds)
        );
    }
}