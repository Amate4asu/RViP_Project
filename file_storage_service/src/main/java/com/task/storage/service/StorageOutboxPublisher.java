package com.task.storage.service;

import com.task.storage.entity.StorageOutboxMessage;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class StorageOutboxPublisher {

    private static final String EXCHANGE =
            "reports.events.exchange";

    private static final String ROUTING_KEY =
            "reports.stored";

    private final StorageOutboxClaimService claimService;
    private final StorageOutboxStateService stateService;
    private final RabbitTemplate rabbitTemplate;

    public StorageOutboxPublisher(
            StorageOutboxClaimService claimService,
            StorageOutboxStateService stateService,
            RabbitTemplate rabbitTemplate
    ) {
        this.claimService = claimService;
        this.stateService = stateService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelay = 3000)
    public void publishPendingEvents() {

        List<StorageOutboxMessage> messages =
                claimService.claimBatch();

        for (StorageOutboxMessage message : messages) {
            try {
                publish(message);
                stateService.markPublished(message.getId());

            } catch (Exception exception) {
                stateService.markFailed(
                        message.getId(),
                        exception.getMessage(),
                        message.getAttempts()
                );
            }
        }
    }

    private void publish(StorageOutboxMessage outbox)
            throws Exception {

        Message event = MessageBuilder
                .withBody(new byte[0])
                .setHeader("eventType", outbox.getEventType())
                .setHeader("sagaId", outbox.getSagaId().toString())
                .setHeader("fileName", outbox.getFileName())
                .setHeader("outboxId", outbox.getId().toString())
                .build();

        CorrelationData correlationData =
                new CorrelationData(outbox.getId().toString());

        rabbitTemplate.send(
                EXCHANGE,
                ROUTING_KEY,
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
                    "RabbitMQ не подтвердил событие: "
                            + confirm.reason()
            );
        }
    }
}