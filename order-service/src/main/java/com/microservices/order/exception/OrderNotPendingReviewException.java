package com.microservices.order.exception;

import com.microservices.order.entity.Order;

public class OrderNotPendingReviewException extends RuntimeException {

    public OrderNotPendingReviewException(Long id, Order.OrderStatus currentStatus) {
        super("Order " + id + " cannot be approved/rejected (current status: " + currentStatus + ")");
    }
}
