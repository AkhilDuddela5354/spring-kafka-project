package com.microservices.fraud.kafka;

import com.microservices.fraud.event.FraudEventPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
public class FraudEventProducer {

    private static final Logger log = LoggerFactory.getLogger(FraudEventProducer.class);

    private final KafkaTemplate<String, FraudEventPayload> kafkaTemplate;
    private final String fraudEventsTopic;

    public FraudEventProducer(
            KafkaTemplate<String, FraudEventPayload> kafkaTemplate,
            @Value("${kafka.topics.fraud-events}") String fraudEventsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.fraudEventsTopic = fraudEventsTopic;
    }

    public void sendFraudApproved(FraudEventPayload payload) {
        send(payload, "approved");
    }

    public void sendFraudRejected(FraudEventPayload payload) {
        send(payload, "rejected");
    }

    private void send(FraudEventPayload payload, String type) {
        String key = String.valueOf(payload.getOrderId());
        CompletableFuture<SendResult<String, FraudEventPayload>> future =
                kafkaTemplate.send(fraudEventsTopic, key, payload);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send fraud {} event for orderId={}", type, payload.getOrderId(), ex);
            } else {
                log.debug("Sent fraud {} event for orderId={}", type, payload.getOrderId());
            }
        });
    }
}
