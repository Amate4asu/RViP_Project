package com.task.storage.service;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

@Component
public class ReportUploadListener {

    private final ObjectService objectService;
    private final ReportEventPublisher eventPublisher;

    public ReportUploadListener(
            ObjectService objectService,
            ReportEventPublisher eventPublisher
    ) {
        this.objectService = objectService;
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = "reports.queue")
    public void handleUpload(Message message) throws Exception {

        byte[] csv = message.getBody();

        String fileName = (String) message.getMessageProperties()
                .getHeaders().get("fileName");

        String contentType = message.getMessageProperties()
                .getContentType();

        String sagaIdHeader = (String) message.getMessageProperties()
                .getHeaders().get("sagaId");

        if (csv.length == 0) {
            throw new IllegalArgumentException("Получен пустой CSV");
        }

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Не указано имя файла");
        }

        if (sagaIdHeader == null) {
            throw new IllegalArgumentException("Не указан sagaId");
        }

        UUID sagaId = UUID.fromString(sagaIdHeader);

        objectService.upload(
                "reports",
                fileName,
                new ByteArrayInputStream(csv),
                contentType
        );

        eventPublisher.publishStored(sagaId, fileName);
    }
}