package com.task.storage.service;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ReportUploadListener {

    private final ReportUploadService reportUploadService;

    public ReportUploadListener(
            ReportUploadService reportUploadService
    ) {
        this.reportUploadService = reportUploadService;
    }

    @RabbitListener(queues = "reports.queue")
    public void handleUpload(Message message) throws Exception {

        byte[] content = message.getBody();

        String fileName = (String) message.getMessageProperties()
                .getHeaders().get("fileName");

        String contentType = message.getMessageProperties()
                .getContentType();

        String sagaIdHeader = (String) message.getMessageProperties()
                .getHeaders().get("sagaId");

        if (content.length == 0) {
            throw new IllegalArgumentException("Получен пустой CSV");
        }

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Не указано имя файла");
        }

        if (sagaIdHeader == null) {
            throw new IllegalArgumentException("Не указан sagaId");
        }

        UUID sagaId = UUID.fromString(sagaIdHeader);

        reportUploadService.upload(
                sagaId,
                fileName,
                contentType,
                content
        );
    }
}