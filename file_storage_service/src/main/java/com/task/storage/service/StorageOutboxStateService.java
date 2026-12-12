package com.task.storage.service;

import com.task.storage.entity.StorageOutboxMessage;
import com.task.storage.repository.StorageOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class StorageOutboxStateService {

    private final StorageOutboxRepository repository;

    public StorageOutboxStateService(
            StorageOutboxRepository repository
    ) {
        this.repository = repository;
    }

    @Transactional
    public void markPublished(UUID id) {

        StorageOutboxMessage message = repository.findById(id)
                .orElseThrow();

        message.markPublished();
    }

    @Transactional
    public void markFailed(
            UUID id,
            String error,
            int attempts
    ) {
        StorageOutboxMessage message = repository.findById(id)
                .orElseThrow();

        long delay = Math.min(
                5L * (1L << Math.min(attempts - 1, 6)),
                300L
        );

        message.markFailed(
                error,
                Instant.now().plusSeconds(delay)
        );
    }
}