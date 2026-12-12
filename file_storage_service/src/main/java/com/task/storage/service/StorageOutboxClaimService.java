package com.task.storage.service;

import com.task.storage.entity.StorageOutboxMessage;
import com.task.storage.entity.StorageOutboxStatus;
import com.task.storage.repository.StorageOutboxRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class StorageOutboxClaimService {

    private final StorageOutboxRepository repository;

    public StorageOutboxClaimService(
            StorageOutboxRepository repository
    ) {
        this.repository = repository;
    }

    @Transactional
    public List<StorageOutboxMessage> claimBatch() {

        Instant now = Instant.now();

        List<StorageOutboxMessage> messages =
                repository.findReady(
                        StorageOutboxStatus.NEW,
                        StorageOutboxStatus.PROCESSING,
                        now,
                        PageRequest.of(0, 20)
                );

        for (StorageOutboxMessage message : messages) {
            message.markProcessing(now.plusSeconds(60));
        }

        return messages;
    }
}