package com.task.report.service;

import com.task.report.entity.ReportSaga;
import com.task.report.repository.ReportSagaRepository;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class ReportStoredListener {

    private final ReportSagaRepository sagaRepository;

    public ReportStoredListener(
            ReportSagaRepository sagaRepository
    ) {
        this.sagaRepository = sagaRepository;
    }

    @RabbitListener(queues = "reports.stored.queue")
    @Transactional
    public void handleStored(Message message) {

        String sagaIdHeader = (String) message.getMessageProperties()
                .getHeaders().get("sagaId");

        if (sagaIdHeader == null) {
            throw new IllegalArgumentException(
                    "В событии ReportStored отсутствует sagaId"
            );
        }

        UUID sagaId = UUID.fromString(sagaIdHeader);

        ReportSaga saga = sagaRepository.findById(sagaId)
                .orElseThrow(() -> new IllegalStateException(
                        "Saga не найдена: " + sagaId
                ));

        saga.markFileStored();
        saga.markCompleted();
    }
}