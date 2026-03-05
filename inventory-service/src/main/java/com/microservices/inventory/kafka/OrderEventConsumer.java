package com.microservices.inventory.kafka;

import com.microservices.inventory.event.OrderCreatedEvent;
import com.microservices.inventory.service.InventoryApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final InventoryApplicationService inventoryApplicationService;

    public OrderEventConsumer(InventoryApplicationService inventoryApplicationService) {
        this.inventoryApplicationService = inventoryApplicationService;
    }

    @KafkaListener(
            topics = "${kafka.topics.order-events}",
            groupId = "${spring.application.name}-order-consumer",
            containerFactory = "orderEventListenerContainerFactory"
    )
    public void consumeOrderCreated(@Payload OrderCreatedEvent event) {
        log.info("Received OrderCreatedEvent for orderId={}", event.getOrderId());
        inventoryApplicationService.processOrderCreated(event);
    }
}
