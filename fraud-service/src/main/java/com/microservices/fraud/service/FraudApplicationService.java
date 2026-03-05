package com.microservices.fraud.service;

import com.microservices.fraud.event.FraudEventPayload;
import com.microservices.fraud.event.OrderCreatedEvent;
import com.microservices.fraud.kafka.FraudEventProducer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class FraudApplicationService {

    private static final Logger log = LoggerFactory.getLogger(FraudApplicationService.class);
    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";

    private final FraudEventProducer fraudEventProducer;

    @Value("${kafka.fraud.amount-threshold:50000}")
    private BigDecimal amountThreshold;

    public void processOrderCreated(OrderCreatedEvent event) {
        BigDecimal amount = event.getAmount();
        if (amount != null && amount.compareTo(amountThreshold) > 0) {
            log.warn("Fraud rejected for orderId={}, amount={} exceeds threshold={}", event.getOrderId(), amount, amountThreshold);
            publishRejected(event);
        } else {
            log.info("Fraud approved for orderId={}, amount={}", event.getOrderId(), amount);
            publishApproved(event);
        }
    }

    private void publishApproved(OrderCreatedEvent event) {
        FraudEventPayload payload = FraudEventPayload.builder()
                .orderId(event.getOrderId())
                .productId(event.getProductId())
                .quantity(event.getQuantity())
                .amount(event.getAmount())
                .status(APPROVED)
                .timestamp(Instant.now())
                .build();
        fraudEventProducer.sendFraudApproved(payload);
    }

    private void publishRejected(OrderCreatedEvent event) {
        FraudEventPayload payload = FraudEventPayload.builder()
                .orderId(event.getOrderId())
                .productId(event.getProductId())
                .quantity(event.getQuantity())
                .amount(event.getAmount())
                .status(REJECTED)
                .timestamp(Instant.now())
                .build();
        fraudEventProducer.sendFraudRejected(payload);
    }
}
