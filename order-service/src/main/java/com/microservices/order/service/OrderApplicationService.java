package com.microservices.order.service;

import com.microservices.order.dto.CreateOrderRequest;
import com.microservices.order.dto.OrderResponse;
import com.microservices.order.entity.Order;
import com.microservices.order.event.OrderCreatedEvent;
import com.microservices.order.kafka.OrderEventProducer;
import com.microservices.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderApplicationService {

    private static final Logger log = LoggerFactory.getLogger(OrderApplicationService.class);

    private final OrderRepository orderRepository;
    private final OrderEventProducer orderEventProducer;
    private final OrderStatusAggregator statusAggregator;
    private final OrderFlowTracker flowTracker;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = Order.builder()
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .amount(request.getAmount())
                .status(Order.OrderStatus.PENDING)
                .build();
        order = orderRepository.save(order);
        log.info("Order created with id={}, status=PENDING", order.getId());

        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(order.getId())
                .productId(order.getProductId())
                .quantity(order.getQuantity())
                .amount(order.getAmount())
                .status(order.getStatus().name())
                .timestamp(java.time.Instant.now())
                .build();
        orderEventProducer.sendOrderCreated(event);
        statusAggregator.registerPendingOrder(order.getId());
        return OrderResponse.fromEntity(order);
    }

    public OrderResponse getOrderById(Long id) {
        return orderRepository.findById(id)
                .map(OrderResponse::fromEntity)
                .orElseThrow(() -> new com.microservices.order.exception.OrderNotFoundException(id));
    }

    public java.util.List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(OrderResponse::fromEntity)
                .toList();
    }

    public com.microservices.order.dto.OrderFlowResponse getOrderFlow(Long id) {
        if (orderRepository.findById(id).isEmpty()) {
            throw new com.microservices.order.exception.OrderNotFoundException(id);
        }
        com.microservices.order.dto.OrderFlowResponse flow = flowTracker.getFlow(id);
        if (flow == null) {
            return com.microservices.order.dto.OrderFlowResponse.builder()
                    .orderId(id)
                    .status("PENDING")
                    .inventoryResult("PENDING")
                    .fraudResult("PENDING")
                    .steps(java.util.List.of("Order created, waiting for Inventory and Fraud results via Kafka..."))
                    .build();
        }
        return flow;
    }

    @Transactional
    public OrderResponse approveOrder(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new com.microservices.order.exception.OrderNotFoundException(id));
        if (order.getStatus() != Order.OrderStatus.PENDING && order.getStatus() != Order.OrderStatus.PENDING_MANUAL_REVIEW) {
            throw new com.microservices.order.exception.OrderNotPendingReviewException(id, order.getStatus());
        }
        order.setStatus(Order.OrderStatus.APPROVED);
        orderRepository.save(order);
        flowTracker.recordManualDecision(id, Order.OrderStatus.APPROVED);
        log.info("Order id={} manually approved", id);
        return OrderResponse.fromEntity(order);
    }

    @Transactional
    public OrderResponse rejectOrder(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new com.microservices.order.exception.OrderNotFoundException(id));
        if (order.getStatus() != Order.OrderStatus.PENDING && order.getStatus() != Order.OrderStatus.PENDING_MANUAL_REVIEW) {
            throw new com.microservices.order.exception.OrderNotPendingReviewException(id, order.getStatus());
        }
        order.setStatus(Order.OrderStatus.REJECTED);
        orderRepository.save(order);
        flowTracker.recordManualDecision(id, Order.OrderStatus.REJECTED);
        log.info("Order id={} manually rejected", id);
        return OrderResponse.fromEntity(order);
    }
}
