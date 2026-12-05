package com.task.storage.service;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class ReportEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public ReportEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishStored(
            UUID sagaId,
            String fileName
    ) throws Exception {

        Message event = MessageBuilder
                .withBody(new byte[0])
                .setHeader("eventType", "ReportStored")
                .setHeader("sagaId", sagaId.toString())
                .setHeader("fileName", fileName)
                .build();

        CorrelationData correlationData =
                new CorrelationData(UUID.randomUUID().toString());

        rabbitTemplate.send(
                "reports.events.exchange",
                "reports.stored",
                event,
                correlationData
        );

        CorrelationData.Confirm confirm =
                correlationData.getFuture().get(
                        10,
                        TimeUnit.SECONDS
                );

        if (!confirm.ack()) {
            throw new IllegalStateException(
                    "Не удалось опубликовать ReportStored: "
                            + confirm.reason()
            );
        }
    }
}