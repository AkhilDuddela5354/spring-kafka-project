# Event Flow Diagram

## Sequence: Create Order → Final Status

```
  User          Order Svc      order-events    Inventory Svc   Fraud Svc   inventory-events   fraud-events   Order Svc
    │                │               │                │             │              │               │            │
    │  POST /orders  │               │                │             │              │               │            │
    │───────────────►│               │                │             │              │               │            │
    │                │ Save PENDING   │                │             │              │               │            │
    │                │───────────────►│                │             │              │               │            │
    │                │                │                │             │              │               │            │
    │                │ OrderCreated   │                │             │              │               │            │
    │                │───────────────────────────────►│             │              │               │            │
    │                │────────────────────────────────────────────►│              │               │            │
    │                │                │                │             │              │               │            │
    │                │                │    Consume     │  Consume    │              │               │            │
    │                │                │◄───────────────│             │              │               │            │
    │                │                │                │◄────────────│              │               │            │
    │                │                │                │             │              │               │            │
    │                │                │  Check stock   │  amount>50k?│              │               │            │
    │                │                │  Approve/Rej  │  Approve/Rej              │               │            │
    │                │                │                │             │              │               │            │
    │                │                │                │ InventoryApproved/Rejected│               │            │
    │                │                │                │──────────────────────────►│               │            │
    │                │                │                │             FraudApproved/Rejected       │            │
    │                │                │                │             │──────────────────────────►│            │
    │                │                │                │             │              │               │            │
    │                │                │                │             │              │  Consume both │            │
    │                │                │                │             │              │◄─────────────│────────────│
    │                │                │                │             │              │               │            │
    │                │  Both approved? → APPROVED       │             │              │  Update DB   │            │
    │                │  Any rejected?  → REJECTED       │             │              │  status     │            │
    │                │                │                │             │              │               │            │
    │  201 + order   │                │                │             │              │               │            │
    │◄───────────────│                │                │             │              │               │            │
    │                │                │                │             │              │               │            │
    │  GET /orders/:id (polling for status)             │             │              │               │            │
    │───────────────►│                │                │             │              │               │            │
    │  Order with    │                │                │             │              │               │            │
    │  APPROVED/     │                │                │             │              │               │            │
    │  REJECTED      │                │                │             │              │               │            │
    │◄───────────────│                │                │             │              │               │            │
```

## Kafka Topics

| Topic             | Producer           | Consumers        | Message Key |
|-------------------|--------------------|------------------|-------------|
| order-events      | Order Service      | Inventory, Fraud | orderId     |
| inventory-events  | Inventory Service  | Order Service    | orderId     |
| fraud-events      | Fraud Service      | Order Service    | orderId     |

## Event Payload (all events)

- `orderId`, `productId`, `quantity`, `amount`, `status`, `timestamp`

## Status Rules

- **Order Service**: Final status = `APPROVED` only if both Inventory and Fraud are approved; otherwise `REJECTED`.
- **Inventory Service**: `APPROVED` if product exists and `stock >= quantity`; else `REJECTED`.
- **Fraud Service**: `REJECTED` if `amount > 50000`; else `APPROVED`.
