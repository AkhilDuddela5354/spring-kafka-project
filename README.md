# Event-Driven Microservices System (Spring Kafka)

Production-style event-driven order processing: **Order Service** → Kafka → **Inventory** and **Fraud** services → Kafka → **Order Service** aggregates and updates final status. No REST between microservices.

## Tech Stack

| Layer | Technologies |
|-------|--------------|
| Frontend | Angular 17, Angular Material, TypeScript |
| Backend | Java 21, Spring Boot 3, Spring Cloud, Spring Data JPA, Spring Kafka, Lombok |
| Infrastructure | Apache Kafka, Zookeeper, MySQL, Docker, Docker Compose |
| Cross-cutting | Spring Cloud Config Server, Spring Cloud API Gateway |

## Project Structure

```
spring-kafka-hackathon/
├── config-server/          # Spring Cloud Config Server (port 8888)
├── api-gateway/            # Spring Cloud Gateway (port 8080)
├── order-service/          # Order API + Kafka producer/consumer (port 8081)
├── inventory-service/      # Inventory check + Kafka (port 8082)
├── fraud-service/         # Fraud check + Kafka (port 8083)
├── angular-app/           # Angular 17 + Material frontend
├── sql/                   # DB schema scripts
├── docs/                  # Architecture & event flow
└── docker-compose.yml
```

## Prerequisites

- **Docker & Docker Compose** (for full stack)
- **OR** for local run: Java 21, Maven 3.9+, Node 20+, Angular CLI 17, MySQL 8, Kafka (e.g. via Docker)

---

## Option 1: Run with Docker Compose (recommended)

### 1. Start infrastructure and services

```bash
# From repo root
docker compose up -d

# Wait for services to be healthy (config → gateway → order, inventory, fraud → angular)
docker compose ps
```

### 2. Open the application

- **Frontend**: http://localhost:4200  
- **API Gateway**: http://localhost:8080 (e.g. http://localhost:8080/orders)  
- **Config Server**: http://localhost:8888  

### 3. Create an order

- In the UI: **Create Order** with e.g. Product ID `101`, Quantity `2`, Amount `2000`.
- Order is created with status **PENDING**; Inventory and Fraud run asynchronously via Kafka.
- On **Order Status** (or list), status will update to **APPROVED** or **REJECTED** once both responses are in.

### 4. Stop

```bash
docker compose down
```

---

## Option 2: Run locally (without Docker)

### 1. Start infrastructure only with Docker

```bash
docker compose up -d zookeeper kafka mysql-order mysql-inventory mysql-fraud
```

### 2. Start Config Server

```bash
cd config-server
mvn spring-boot:run
# Config Server: http://localhost:8888
```

### 3. Start API Gateway

```bash
cd api-gateway
mvn spring-boot:run
# API Gateway: http://localhost:8080
```

### 4. Start backend services (in separate terminals)

```bash
# Order Service (uses MySQL on 3306, Kafka localhost:9092)
cd order-service
mvn spring-boot:run

# Inventory Service (MySQL 3307, Kafka 9092)
cd inventory-service
mvn spring-boot:run

# Fraud Service (Kafka 9092)
cd fraud-service
mvn spring-boot:run
```

For **Inventory** and **Order** to use MySQL from Docker, ensure:

- `order-service`: `MYSQL_HOST=localhost` `MYSQL_PORT=3306` (or leave default).
- `inventory-service`: use port **3307** for local MySQL (e.g. `MYSQL_PORT=3307` and run MySQL on 3307, or point to your DB).

If you use Docker only for Kafka and MySQL, typical defaults in `application.yml` are already `localhost:9092` and `localhost:3306` / `3307`.

### 5. Run Angular frontend

```bash
cd angular-app
npm install
npm run start
# Frontend: http://localhost:4200
```

Set **API base URL** to the gateway: in `src/environments/environment.ts` use `apiUrl: 'http://localhost:8080'` (already set for dev).

### 6. Test flow

- Create order via UI or:  
  `curl -X POST http://localhost:8080/orders -H "Content-Type: application/json" -d '{"productId":101,"quantity":2,"amount":2000}'`
- Get order:  
  `curl http://localhost:8080/orders/1`  
  Status will move from `PENDING` to `APPROVED` or `REJECTED` after Inventory and Fraud events.

---

## Kafka Topics

| Topic | Purpose |
|-------|---------|
| `order-events` | Order Service publishes **OrderCreated**; Inventory and Fraud consume |
| `inventory-events` | Inventory Service publishes approved/rejected; Order Service consumes |
| `fraud-events` | Fraud Service publishes approved/rejected; Order Service consumes |

**Message key**: `orderId` (string).  
**Serialization**: JSON.

---

## Configuration

- **Config Server** (port 8888) holds `order-service.yml`, `inventory-service.yml`, `fraud-service.yml`, `api-gateway.yml`.
- Services can run without Config Server by using their own `application.yml` (e.g. local profile).
- **API Gateway** routes `/orders/**` to Order Service.

---

## Database Schemas

- **Order DB** (`order_db`): `orders` — id, product_id, quantity, amount, status, created_at.
- **Inventory DB** (`inventory_db`): `products` — id, name, stock.
- Scripts: `sql/order_db_schema.sql`, `sql/inventory_db_schema.sql`.

---

## Scenario: See Services Talk (Approve + Inventory for Every Order)

Every order goes through **inventory** and **fraud** over Kafka. To see it:

1. **UI**: Create an order at http://localhost:4200 (e.g. Product ID **1**, Quantity 2, Amount 2000). Open the order → **Order Status** page shows **Event flow (services talking via Kafka)** with Inventory/Fraud results and step-by-step events.
2. **API**: `GET /orders/{id}/flow` returns the same flow (inventoryResult, fraudResult, steps).
3. **Script**: `./scripts/run-scenario.sh` creates an order and prints order + flow.

Inventory has products **1–101** with stock 100 each; use productId 1–101 and quantity ≤ 100 for approval. See [docs/SCENARIO.md](docs/SCENARIO.md) for full scenario and examples (approved vs rejected by inventory/fraud).

## Documentation

- **Architecture**: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)  
- **Event flow**: [docs/EVENT_FLOW.md](docs/EVENT_FLOW.md)  
- **Scenario (approve + see services talk)**: [docs/SCENARIO.md](docs/SCENARIO.md)

---

## Summary

- **Order Service**: REST API, persists order as PENDING, publishes **OrderCreated** to `order-events`, consumes `inventory-events` and `fraud-events`, then sets final status APPROVED/REJECTED.
- **Inventory Service**: Consumes `order-events`, checks product stock, publishes to `inventory-events` (APPROVED/REJECTED).
- **Fraud Service**: Consumes `order-events`, applies amount threshold (e.g. 50000), publishes to `fraud-events` (APPROVED/REJECTED).
- **Frontend**: Angular 17 + Material; Create Order, Order List, Order Status (with polling until final status).

All inter-service communication is **Kafka-only**; the only REST is between the frontend and the API Gateway, and between the Gateway and Order Service.
