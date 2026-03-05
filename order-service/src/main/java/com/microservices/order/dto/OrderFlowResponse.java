package com.microservices.order.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderFlowResponse {

    private Long orderId;
    private String status;
    private String inventoryResult;  // PENDING, APPROVED, REJECTED
    private String fraudResult;      // PENDING, APPROVED, REJECTED
    private List<String> steps;      // human-readable flow
}
