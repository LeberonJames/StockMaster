package com.example.backend.mq;

import com.example.backend.config.RabbitMqConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class BacktestProducer {

    private final RabbitTemplate rabbitTemplate;

    public BacktestProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendBacktestTask(BacktestTaskMessage message) {
        rabbitTemplate.convertAndSend(RabbitMqConfig.BACKTEST_QUEUE, message);
    }
}