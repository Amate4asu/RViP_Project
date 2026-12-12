package com.task.report.service;

import com.task.report.entity.ReportSaga;
import com.task.report.repository.ReportSagaRepository;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.task.report.entity.SagaStatus;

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

        if (saga.getStatus() == SagaStatus.COMPLETED) {
            return;
        }

        if (saga.getStatus() != SagaStatus.UPLOAD_REQUESTED
                && saga.getStatus() != SagaStatus.FILE_STORED) {
            throw new IllegalStateException(
                    "Нельзя завершить Saga из состояния: "
                            + saga.getStatus()
            );
        }

        saga.markFileStored();
        saga.markCompleted();
    }
}