package com.microservices.inventory.event;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Base payload for inventory-events (InventoryApproved / InventoryRejected).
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
