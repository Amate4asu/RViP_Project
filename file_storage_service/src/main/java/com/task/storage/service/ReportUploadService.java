package com.task.storage.service;

import com.task.storage.entity.StorageOutboxMessage;
import com.task.storage.repository.StorageOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.util.UUID;

@Service
public class ReportUploadService {

    private final ObjectService objectService;
    private final StorageOutboxRepository outboxRepository;

    public ReportUploadService(
            ObjectService objectService,
            StorageOutboxRepository outboxRepository
    ) {
        this.objectService = objectService;
        this.outboxRepository = outboxRepository;
    }

    @Transactional
    public void upload(
            UUID sagaId,
            String fileName,
            String contentType,
            byte[] content
    ) throws Exception {

        objectService.upload(
                "reports",
                fileName,
                new ByteArrayInputStream(content),
                contentType
        );

        outboxRepository.save(
                new StorageOutboxMessage(
                        "ReportStored",
                        sagaId,
                        fileName
                )
        );
    }
}