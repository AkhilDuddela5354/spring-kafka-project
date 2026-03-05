# Event-Driven Microservices Architecture

## High-Level Architecture Diagram

```
                                    ┌─────────────────────────────────────────┐
                                    │           Angular Frontend               │
                                    │  (Create Order | Order List | Status)   │
                                    └─────────────────────┬───────────────────┘
                                                          │ HTTP
                                                          ▼
┌──────────────┐     ┌─────────────────────────────────────────────────────────────┐
│ Config Server│     │                    API Gateway (8080)                        │
│   (8888)     │◄────│  Routes: /orders/** → Order Service   Global Logging Filter  │
└──────┬───────┘     └─────────────────────┬───────────────────────────────────────┘
       │                                  │
       │ config                           │ REST
       ▼                                  ▼
┌──────────────────────────────────────────────────────────────────────────────────┐
│                         Order Service (8081)                                      │
│  REST: POST /orders, GET /orders, GET /orders/:id                                 │
│  DB: order_db (orders table)                                                      │
│  Kafka: Produces → order-events  |  Consumes ← inventory-events, fraud-events   │
└──────┬───────────────────────────────────────────────────────────────────────────┘
       │
       │ order-events (orderId key)
       ├──────────────────────────────┬──────────────────────────────┐
       ▼                              ▼                              │
┌─────────────────────┐    ┌─────────────────────┐                   │
│ Inventory Service   │    │   Fraud Service     │                   │
│      (8082)         │    │      (8083)         │                   │
│ DB: inventory_db    │    │ (no DB / fraud_db)  │                   │
│ products table      │    │ Amount > 50k → Reject                   │
│ Stock check         │    │ Else → Approve      │                   │
│ → inventory-events  │    │ → fraud-events     │                   │
└──────────┬──────────┘    └──────────┬──────────┘                   │
           │                           │                              │
           │ inventory-events          │ fraud-events                 │
           └───────────────────────────┴──────────────────────────────┘
                                      │
                                      ▼
                            Order Service aggregates
                            → APPROVED / REJECTED
```

## Infrastructure

| Component        | Port  | Description                    |
|-----------------|-------|--------------------------------|
| Zookeeper       | 2181  | Kafka coordination             |
| Kafka           | 9092  | Event broker                   |
| MySQL (order)   | 3306  | order_db                       |
| MySQL (inventory)| 3307 | inventory_db                   |
| MySQL (fraud)   | 3308  | fraud_db                       |
| Config Server   | 8888  | Centralized configuration      |
| API Gateway     | 8080  | Single entry for REST          |
| Order Service   | 8081  | Order lifecycle & aggregation  |
| Inventory Service| 8082 | Stock validation               |
| Fraud Service   | 8083  | Amount-based fraud check       |
| Angular (nginx) | 4200  | Frontend                       |

## Design Principles

- **No REST between microservices**: All inter-service communication is via Kafka.
- **Event-driven**: Order flow is asynchronous; Order Service waits for Inventory and Fraud results on Kafka.
- **Per-service databases**: Each service has its own MySQL database (or none for Fraud).
- **Config Server**: All services pull configuration from Config Server (optional in local dev).
- **API Gateway**: Single entry point for the frontend; routes `/orders` to Order Service.
