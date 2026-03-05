package com.microservices.order.event;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Generic payload for events consumed from inventory-events topic.
 * status is APPROVED or REJECTED.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryEventPayload {

    private Long orderId;
    private Long productId;
    private Integer quantity;
    private BigDecimal amount;
    private String status;
    private Instant timestamp;
}
