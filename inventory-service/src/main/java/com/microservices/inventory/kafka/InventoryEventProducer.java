package com.microservices.inventory.kafka;

import com.microservices.inventory.event.InventoryEventPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
public class InventoryEventProducer {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventProducer.class);

    private final KafkaTemplate<String, InventoryEventPayload> kafkaTemplate;
    private final String inventoryEventsTopic;

    public InventoryEventProducer(
            KafkaTemplate<String, InventoryEventPayload> kafkaTemplate,
            @Value("${kafka.topics.inventory-events}") String inventoryEventsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.inventoryEventsTopic = inventoryEventsTopic;
    }

    public void sendInventoryApproved(InventoryEventPayload payload) {
        send(payload, "approved");
    }

    public void sendInventoryRejected(InventoryEventPayload payload) {
        send(payload, "rejected");
    }

    private void send(InventoryEventPayload payload, String type) {
        String key = String.valueOf(payload.getOrderId());
        CompletableFuture<SendResult<String, InventoryEventPayload>> future =
                kafkaTemplate.send(inventoryEventsTopic, key, payload);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send inventory {} event for orderId={}", type, payload.getOrderId(), ex);
            } else {
                log.debug("Sent inventory {} event for orderId={}", type, payload.getOrderId());
            }
        });
    }
}
