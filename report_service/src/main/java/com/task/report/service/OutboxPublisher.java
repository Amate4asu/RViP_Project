package com.task.report.service;

import com.task.report.config.RabbitMQConfig;
import com.task.report.entity.OutboxMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxPublisher {

    private final OutboxClaimService claimService;
    private final OutboxStateService stateService;
    private final RabbitTemplate rabbitTemplate;

    public OutboxPublisher(
            OutboxClaimService claimService,
            OutboxStateService stateService,
            RabbitTemplate rabbitTemplate
    ) {
        this.claimService = claimService;
        this.stateService = stateService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelay = 3000)
    public void publishPendingMessages() {
        List<OutboxMessage> messages =
                claimService.claimBatch();

        for (OutboxMessage message : messages) {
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

    private void publish(OutboxMessage outbox)
            throws Exception {

        Message message = MessageBuilder
                .withBody(outbox.getPayload())
                .setContentType(outbox.getContentType())
                .setHeader("fileName", outbox.getFileName())
                .setHeader("sagaId", outbox.getSagaId().toString())
                .setHeader("outboxId", outbox.getId().toString())
                .build();

        CorrelationData correlationData =
                new CorrelationData(outbox.getId().toString());

        rabbitTemplate.send(
                RabbitMQConfig.REPORT_EXCHANGE,
                RabbitMQConfig.REPORT_ROUTING_KEY,
                message,
                correlationData
        );

        CorrelationData.Confirm confirm =
                correlationData.getFuture().get(
                        10,
                        TimeUnit.SECONDS
                );

        if (!confirm.ack()) {
            throw new IllegalStateException(
                    "RabbitMQ rejected message: "
                            + confirm.reason()
            );
        }
    }
}