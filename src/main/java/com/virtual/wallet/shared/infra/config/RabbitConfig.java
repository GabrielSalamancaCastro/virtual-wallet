package com.virtual.wallet.shared.infra.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    // === Exchange ===
    public static final String TRANSFER_EXCHANGE = "transfer.exchange";
    public static final String SETTLEMENT_EXCHANGE = "settlement.exchange";

    // === Queues ===
    public static final String TRANSFER_COMPLETED_QUEUE = "transfer.completed.queue";
    public static final String TRANSFER_FAILED_QUEUE = "transfer.failed.queue";
    public static final String SETTLEMENT_QUEUE = "settlement.queue";

    // === Dead Letter ===
    public static final String TRANSFER_DLQ = "transfer.dlq";
    public static final String TRANSFER_DLX = "transfer.dlx";

    // === Routing Keys ===
    public static final String RK_TRANSFER_COMPLETED = "transfer.completed";
    public static final String RK_TRANSFER_FAILED = "transfer.failed";
    public static final String RK_SETTLEMENT_GENERATE = "settlement.generate";

    // ---------- Exchanges ----------
    @Bean
    public TopicExchange transferExchange() {
        return ExchangeBuilder.topicExchange(TRANSFER_EXCHANGE).durable(true).build();
    }

    @Bean
    public DirectExchange settlementExchange() {
        return ExchangeBuilder.directExchange(SETTLEMENT_EXCHANGE).durable(true).build();
    }

    @Bean
    public DirectExchange transferDlx() {
        return ExchangeBuilder.directExchange(TRANSFER_DLX).durable(true).build();
    }

    // ---------- Queues ----------
    @Bean
    public Queue transferCompletedQueue() {
        return QueueBuilder.durable(TRANSFER_COMPLETED_QUEUE)
                .withArgument("x-dead-letter-exchange", TRANSFER_DLX)
                .withArgument("x-dead-letter-routing-key", TRANSFER_DLQ)
                .build();
    }

    @Bean
    public Queue transferFailedQueue() {
        return QueueBuilder.durable(TRANSFER_FAILED_QUEUE)
                .withArgument("x-dead-letter-exchange", TRANSFER_DLX)
                .withArgument("x-dead-letter-routing-key", TRANSFER_DLQ)
                .build();
    }

    @Bean
    public Queue settlementQueue() {
        return QueueBuilder.durable(SETTLEMENT_QUEUE).build();
    }

    @Bean
    public Queue transferDlq() {
        return QueueBuilder.durable(TRANSFER_DLQ).build();
    }

    // ---------- Bindings ----------
    @Bean
    public Binding transferCompletedBinding() {
        return BindingBuilder.bind(transferCompletedQueue())
                .to(transferExchange())
                .with(RK_TRANSFER_COMPLETED);
    }

    @Bean
    public Binding transferFailedBinding() {
        return BindingBuilder.bind(transferFailedQueue())
                .to(transferExchange())
                .with(RK_TRANSFER_FAILED);
    }

    @Bean
    public Binding settlementBinding() {
        return BindingBuilder.bind(settlementQueue())
                .to(settlementExchange())
                .with(RK_SETTLEMENT_GENERATE);
    }

    @Bean
    public Binding transferDlqBinding() {
        return BindingBuilder.bind(transferDlq())
                .to(transferDlx())
                .with(TRANSFER_DLQ);
    }

    // ---------- Serialización ----------
    //@Bean
    //public MessageConverter jsonMessageConverter() {
    //    return new Jackson2JsonMessageConverter();
    //}
}
