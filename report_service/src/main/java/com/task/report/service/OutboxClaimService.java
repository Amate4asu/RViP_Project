package com.task.report.service;

import com.task.report.entity.OutboxMessage;
import com.task.report.entity.OutboxStatus;
import com.task.report.repository.OutboxRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class OutboxClaimService {

    private final OutboxRepository repository;

    public OutboxClaimService(OutboxRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public List<OutboxMessage> claimBatch() {
        Instant now = Instant.now();

        List<OutboxMessage> messages =
                repository.findReadyMessages(
                        OutboxStatus.NEW,
                        OutboxStatus.PROCESSING,
                        now,
                        PageRequest.of(0, 20)
                );

        for (OutboxMessage message : messages) {
            message.markProcessing(now.plusSeconds(60));
        }

        return messages;
    }
}