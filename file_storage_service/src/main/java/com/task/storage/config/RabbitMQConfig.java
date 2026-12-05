
package com.task.storage.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String REPORT_EXCHANGE = "reports.exchange";
    public static final String REPORT_QUEUE = "reports.queue";
    public static final String REPORT_ROUTING_KEY = "reports.csv";

    @Bean
    public DirectExchange reportExchange() {
        return new DirectExchange(REPORT_EXCHANGE, true, false);
    }

    @Bean
    public Queue reportQueue() {
        return QueueBuilder
                .durable(REPORT_QUEUE)
                .build();
    }

    @Bean
    public Binding reportBinding(
            Queue reportQueue,
            DirectExchange reportExchange
    ) {
        return BindingBuilder
                .bind(reportQueue)
                .to(reportExchange)
                .with(REPORT_ROUTING_KEY);
    }

    @Bean
    public DirectExchange reportsEventsExchange() {
        return new DirectExchange(
                "reports.events.exchange",
                true,
                false
        );
    }

    @Bean
    public Queue reportsStoredQueue() {
        return new Queue("reports.stored.queue", true);
    }

    @Bean
    public Binding reportsStoredBinding(
            Queue reportsStoredQueue,
            DirectExchange reportsEventsExchange
    ) {
        return BindingBuilder
                .bind(reportsStoredQueue)
                .to(reportsEventsExchange)
                .with("reports.stored");
    }
}
