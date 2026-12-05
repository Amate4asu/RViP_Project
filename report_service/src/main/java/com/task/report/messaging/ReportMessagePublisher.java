package com.task.report.messaging;

import com.task.report.config.RabbitMQConfig;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class ReportMessagePublisher {

    private final RabbitTemplate rabbitTemplate;

    public ReportMessagePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishReport(String fileName, byte[] fileContent) {

        MessageProperties properties = new MessageProperties();

        properties.setContentType("text/csv");
        properties.setHeader("fileName", fileName);
        properties.setHeader("contentType", "text/csv");

        Message message = new Message(
                fileContent,
                properties
        );

        rabbitTemplate.send(
                RabbitMQConfig.REPORT_EXCHANGE,
                RabbitMQConfig.REPORT_ROUTING_KEY,
                message
        );
    }
}
