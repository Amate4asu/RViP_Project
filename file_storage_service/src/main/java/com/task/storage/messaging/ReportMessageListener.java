
package com.task.storage.messaging;

import com.task.storage.config.RabbitMQConfig;
import com.task.storage.service.ObjectService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@Component
public class ReportMessageListener {

    private static final Logger log =
            LoggerFactory.getLogger(ReportMessageListener.class);

    private final ObjectService objectService;
    private final String reportsBucket;

    public ReportMessageListener(
            ObjectService objectService,
            @Value("${file.storage.reports-bucket:reports}")
            String reportsBucket
    ) {
        this.objectService = objectService;
        this.reportsBucket = reportsBucket;
    }

    @RabbitListener(queues = RabbitMQConfig.REPORT_QUEUE)
    public void receiveReport(Message message) throws IOException {

        // Получаем содержимое сообщения
        byte[] fileContent = message.getBody();

        // Получаем заголовки
        Object fileNameHeader =
                message.getMessageProperties()
                        .getHeaders()
                        .get("fileName");

        Object contentTypeHeader =
                message.getMessageProperties()
                        .getHeaders()
                        .get("contentType");

        if (!(fileNameHeader instanceof String fileName)
                || !fileName.matches("[A-Za-z0-9._-]+\\.csv")) {
            throw new IllegalArgumentException(
                    "Получено недопустимое имя CSV-файла"
            );
        }

        if (fileContent == null || fileContent.length == 0) {
            throw new IllegalArgumentException(
                    "Получен пустой CSV-файл"
            );
        }

        String contentType =
                contentTypeHeader instanceof String value
                        ? value
                        : "text/csv";

        log.info(
                "Получен отчёт из RabbitMQ: {}, размер: {} байт",
                fileName,
                fileContent.length
        );

        objectService.upload(
                reportsBucket,
                fileName,
                new ByteArrayInputStream(fileContent),
                contentType
        );

        log.info(
                "Отчёт успешно сохранён в S3-бакет: {}, объект: {}",
                reportsBucket,
                fileName
        );
    }
}
