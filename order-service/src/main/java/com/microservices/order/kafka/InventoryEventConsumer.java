package com.microservices.order.kafka;

import com.microservices.order.event.InventoryEventPayload;
import com.microservices.order.service.OrderStatusAggregator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class InventoryEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventConsumer.class);
    private static final String APPROVED = "APPROVED";

    private final OrderStatusAggregator statusAggregator;

    public InventoryEventConsumer(OrderStatusAggregator statusAggregator) {
        this.statusAggregator = statusAggregator;
    }

    @KafkaListener(
            topics = "${kafka.topics.inventory-events}",
            groupId = "${spring.application.name}-inventory-consumer",
            containerFactory = "inventoryListenerContainerFactory"
    )
    public void consume(@Payload InventoryEventPayload event) {
        log.info("Received inventory event for orderId={}, status={}", event.getOrderId(), event.getStatus());
        if (APPROVED.equalsIgnoreCase(event.getStatus())) {
            statusAggregator.onInventoryApproved(event.getOrderId());
        } else {
            statusAggregator.onInventoryRejected(event.getOrderId());
        }
    }
}
