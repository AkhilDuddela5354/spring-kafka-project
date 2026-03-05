package com.microservices.inventory.service;

import com.microservices.inventory.entity.Product;
import com.microservices.inventory.event.OrderCreatedEvent;
import com.microservices.inventory.event.InventoryEventPayload;
import com.microservices.inventory.kafka.InventoryEventProducer;
import com.microservices.inventory.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class InventoryApplicationService {

    private static final Logger log = LoggerFactory.getLogger(InventoryApplicationService.class);
    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";

    private final ProductRepository productRepository;
    private final InventoryEventProducer inventoryEventProducer;

    @Transactional
    public void processOrderCreated(OrderCreatedEvent event) {
        Long productId = event.getProductId();
        Integer quantity = event.getQuantity();
        Product product = productRepository.findById(productId).orElse(null);

        if (product == null) {
            log.warn("Product not found for productId={}, rejecting orderId={}", productId, event.getOrderId());
            publishRejected(event);
            return;
        }

        if (product.getStock() >= quantity) {
            product.setStock(product.getStock() - quantity);
            productRepository.save(product);
            log.info("Inventory approved for orderId={}, productId={}, quantity={}", event.getOrderId(), productId, quantity);
            publishApproved(event);
        } else {
            log.warn("Insufficient stock for productId={}, required={}, available={}", productId, quantity, product.getStock());
            publishRejected(event);
        }
    }

    private void publishApproved(OrderCreatedEvent event) {
        InventoryEventPayload payload = InventoryEventPayload.builder()
                .orderId(event.getOrderId())
                .productId(event.getProductId())
                .quantity(event.getQuantity())
                .amount(event.getAmount())
                .status(APPROVED)
                .timestamp(Instant.now())
                .build();
        inventoryEventProducer.sendInventoryApproved(payload);
    }

    private void publishRejected(OrderCreatedEvent event) {
        InventoryEventPayload payload = InventoryEventPayload.builder()
                .orderId(event.getOrderId())
                .productId(event.getProductId())
                .quantity(event.getQuantity())
                .amount(event.getAmount())
                .status(REJECTED)
                .timestamp(Instant.now())
                .build();
        inventoryEventProducer.sendInventoryRejected(payload);
    }
}
