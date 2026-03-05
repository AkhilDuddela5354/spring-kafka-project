package com.microservices.order.service;

import com.microservices.order.dto.OrderFlowResponse;
import com.microservices.order.entity.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks the event flow per order so users can see how services communicated
 * (Order → Inventory, Fraud → Order).
 */
@Component
public class OrderFlowTracker {

    private static final Logger log = LoggerFactory.getLogger(OrderFlowTracker.class);
    private static final int MAX_FLOWS = 10_000;

    private final Map<Long, FlowState> flowByOrderId = new ConcurrentHashMap<>();
    private final List<Long> orderIdInsertOrder = new ArrayList<>();

    public synchronized void recordCreated(Long orderId) {
        flowByOrderId.computeIfAbsent(orderId, id -> {
            maybeEvictOldest();
            orderIdInsertOrder.add(id);
            return new FlowState();
        });
        flowByOrderId.get(orderId).steps.add("Order created → published to order-events (Inventory & Fraud consume)");
        log.info("Flow orderId={}: Order created, event published to Kafka", orderId);
    }

    public void recordInventoryResult(Long orderId, boolean approved) {
        String result = approved ? "APPROVED" : "REJECTED";
        FlowState state = flowByOrderId.get(orderId);
        if (state == null) return;
        synchronized (state) {
            state.inventoryResult = result;
            state.steps.add("Inventory Service → " + result + " → inventory-events → Order Service");
        }
        log.info("Flow orderId={}: Inventory result={}", orderId, result);
    }

    public void recordFraudResult(Long orderId, boolean approved) {
        String result = approved ? "APPROVED" : "REJECTED";
        FlowState state = flowByOrderId.get(orderId);
        if (state == null) return;
        synchronized (state) {
            state.fraudResult = result;
            state.steps.add("Fraud Service → " + result + " → fraud-events → Order Service");
        }
        log.info("Flow orderId={}: Fraud result={}", orderId, result);
    }

    public void recordPendingManualReview(Long orderId) {
        FlowState state = flowByOrderId.get(orderId);
        if (state == null) return;
        synchronized (state) {
            state.finalStatus = "PENDING_MANUAL_REVIEW";
            state.steps.add("Both Inventory & Fraud approved → Awaiting manual Approve/Reject in UI");
        }
        log.info("Flow orderId={}: Pending manual review", orderId);
    }

    public void recordFinal(Long orderId, Order.OrderStatus status) {
        FlowState state = flowByOrderId.get(orderId);
        if (state == null) return;
        synchronized (state) {
            state.finalStatus = status.name();
            state.steps.add("Order Service aggregated both → Final status: " + status.name());
        }
        log.info("Flow orderId={}: Final status={}", orderId, status);
    }

    public void recordManualDecision(Long orderId, Order.OrderStatus status) {
        FlowState state = flowByOrderId.get(orderId);
        if (state == null) return;
        synchronized (state) {
            state.finalStatus = status.name();
            state.steps.add("Manual decision → " + status.name());
        }
        log.info("Flow orderId={}: Manual decision={}", orderId, status);
    }

    public OrderFlowResponse getFlow(Long orderId) {
        FlowState state = flowByOrderId.get(orderId);
        if (state == null) {
            return null;
        }
        synchronized (state) {
            return OrderFlowResponse.builder()
                    .orderId(orderId)
                    .status(state.finalStatus != null ? state.finalStatus : "PENDING")
                    .inventoryResult(state.inventoryResult != null ? state.inventoryResult : "PENDING")
                    .fraudResult(state.fraudResult != null ? state.fraudResult : "PENDING")
                    .steps(new ArrayList<>(state.steps))
                    .build();
        }
    }

    private synchronized void maybeEvictOldest() {
        while (orderIdInsertOrder.size() >= MAX_FLOWS) {
            Long oldest = orderIdInsertOrder.remove(0);
            flowByOrderId.remove(oldest);
        }
    }

    private static class FlowState {
        String inventoryResult;
        String fraudResult;
        String finalStatus;
        final List<String> steps = new ArrayList<>();
    }
}
