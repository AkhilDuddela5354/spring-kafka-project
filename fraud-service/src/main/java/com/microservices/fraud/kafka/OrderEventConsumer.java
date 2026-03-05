package com.microservices.fraud.kafka;

import com.microservices.fraud.event.OrderCreatedEvent;
import com.microservices.fraud.service.FraudApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final FraudApplicationService fraudApplicationService;

    public OrderEventConsumer(FraudApplicationService fraudApplicationService) {
        this.fraudApplicationService = fraudApplicationService;
    }

    @KafkaListener(
            topics = "${kafka.topics.order-events}",
            groupId = "${spring.application.name}-order-consumer",
            containerFactory = "orderEventListenerContainerFactory"
    )
    public void consumeOrderCreated(@Payload OrderCreatedEvent event) {
        log.info("Received OrderCreatedEvent for orderId={}", event.getOrderId());
        fraudApplicationService.processOrderCreated(event);
    }
}
