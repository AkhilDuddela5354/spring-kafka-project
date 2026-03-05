package com.microservices.order.kafka;

import com.microservices.order.event.FraudEventPayload;
import com.microservices.order.service.OrderStatusAggregator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class FraudEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(FraudEventConsumer.class);
    private static final String APPROVED = "APPROVED";

    private final OrderStatusAggregator statusAggregator;

    public FraudEventConsumer(OrderStatusAggregator statusAggregator) {
        this.statusAggregator = statusAggregator;
    }

    @KafkaListener(
            topics = "${kafka.topics.fraud-events}",
            groupId = "${spring.application.name}-fraud-consumer",
            containerFactory = "fraudListenerContainerFactory"
    )
    public void consume(@Payload FraudEventPayload event) {
        log.info("Received fraud event for orderId={}, status={}", event.getOrderId(), event.getStatus());
        if (APPROVED.equalsIgnoreCase(event.getStatus())) {
            statusAggregator.onFraudApproved(event.getOrderId());
        } else {
            statusAggregator.onFraudRejected(event.getOrderId());
        }
    }
}
