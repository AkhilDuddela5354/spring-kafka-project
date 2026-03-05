package com.microservices.order.service;

import com.microservices.order.entity.Order;
import com.microservices.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class OrderStatusAggregator {

    private static final Logger log = LoggerFactory.getLogger(OrderStatusAggregator.class);

    private final OrderRepository orderRepository;
    private final OrderFlowTracker flowTracker;
    private final Map<Long, PendingResponses> pendingByOrderId = new ConcurrentHashMap<>();

    public void registerPendingOrder(Long orderId) {
        pendingByOrderId.put(orderId, new PendingResponses());
        flowTracker.recordCreated(orderId);
    }

    public void onInventoryApproved(Long orderId) {
        flowTracker.recordInventoryResult(orderId, true);
        applyResponse(orderId, true, true);
    }

    public void onInventoryRejected(Long orderId) {
        flowTracker.recordInventoryResult(orderId, false);
        applyResponse(orderId, true, false);
    }

    public void onFraudApproved(Long orderId) {
        flowTracker.recordFraudResult(orderId, true);
        applyResponse(orderId, false, true);
    }

    public void onFraudRejected(Long orderId) {
        flowTracker.recordFraudResult(orderId, false);
        applyResponse(orderId, false, false);
    }

    private void applyResponse(Long orderId, boolean isInventory, boolean approved) {
        PendingResponses pending = pendingByOrderId.get(orderId);
        if (pending == null) {
            log.warn("Received response for unknown orderId={}", orderId);
            return;
        }
        if (isInventory) {
            pending.inventoryReceived = true;
            pending.inventoryApproved = approved;
        } else {
            pending.fraudReceived = true;
            pending.fraudApproved = approved;
        }
        if (pending.inventoryReceived && pending.fraudReceived) {
            try {
                Order.OrderStatus nextStatus = (pending.inventoryApproved && pending.fraudApproved)
                        ? Order.OrderStatus.PENDING_MANUAL_REVIEW
                        : Order.OrderStatus.REJECTED;
                if (nextStatus == Order.OrderStatus.PENDING_MANUAL_REVIEW) {
                    flowTracker.recordPendingManualReview(orderId);
                } else {
                    flowTracker.recordFinal(orderId, nextStatus);
                }
                orderRepository.findById(orderId).ifPresent(order -> {
                    order.setStatus(nextStatus);
                    orderRepository.save(order);
                    log.info("Order orderId={} → {} (awaiting manual review if approved)", orderId, nextStatus);
                });
            } finally {
                pendingByOrderId.remove(orderId);
            }
        }
    }

    private static class PendingResponses {
        boolean inventoryReceived;
        boolean fraudReceived;
        boolean inventoryApproved;
        boolean fraudApproved;
    }
}
