# E-Commerce Order Management System

A production-grade e-commerce backend built with **Java 21** and **Spring Boot 3**, featuring Apache Kafka event streaming, Redis caching, JWT security, and Flyway database migrations.

## Features

- **Order Lifecycle Management** — State machine for order status transitions: `PENDING → CONFIRMED → PROCESSING → SHIPPED → DELIVERED`
- **Apache Kafka Event Streaming** — `ORDER_CREATED` and `ORDER_STATUS_CHANGED` events published on every order action
- **Redis Caching** — Product catalog cached with per-entity TTL config; cache eviction on updates
- **Optimistic Locking** — `@Version` on Product entity prevents overselling under concurrent requests
- **Atomic Stock Decrement** — Single SQL update with row-level check prevents race conditions
- **JWT Security** — Stateless auth with access + refresh tokens; method-level `@PreAuthorize` for role gating
- **Flyway Migrations** — Versioned SQL migrations managed by Flyway
- **Spring Actuator** — `/actuator/health`, `/actuator/metrics` for production monitoring
- **Global Exception Handling** — RFC 7807 Problem Details response format
- **Swagger / OpenAPI 3** — Full API documentation at `/swagger-ui.html`
- **Docker Compose** — Full stack with Postgres, Redis, Kafka, Zookeeper, and Kafka UI

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3 |
| Security | Spring Security + JWT (JJWT 0.12) |
| Database | PostgreSQL 16 + Spring Data JPA |
| Migrations | Flyway |
| Cache | Redis 7 + Spring Cache |
| Messaging | Apache Kafka + Spring Kafka |
| Docs | SpringDoc OpenAPI 3 / Swagger UI |
| Build | Maven 3 |
| Containerization | Docker + Docker Compose |
| CI/CD | GitHub Actions |

## Quick Start

### Prerequisites
- Java 21+
- Docker & Docker Compose

### Run with Docker (Full Stack)
```bash
git clone https://github.com/yourusername/ecommerce-order-management.git
cd ecommerce-order-management
cp .env.example .env    # set JWT_SECRET

docker compose up -d
```

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Kafka UI: `http://localhost:8090`

### Local Development
```bash
# Start dependencies only
docker compose up postgres redis kafka zookeeper -d

# Run app
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

## API Overview

### Authentication
```
POST /api/v1/auth/register     Register new user
POST /api/v1/auth/login        Login → access + refresh tokens
```

### Products (public read, admin write)
```
GET    /api/v1/products              List products (search, category filter, pageable)
GET    /api/v1/products/{id}         Get product detail
POST   /api/v1/products              Create product [ADMIN/SELLER]
PATCH  /api/v1/products/{id}         Update product [ADMIN/SELLER]
DELETE /api/v1/products/{id}         Soft-delete [ADMIN]
```

### Orders (authenticated)
```
POST   /api/v1/orders                Place order → publishes Kafka event
GET    /api/v1/orders                My order history (pageable)
GET    /api/v1/orders/{id}           Order detail with items
PATCH  /api/v1/orders/{id}/status    Update status [ADMIN] → publishes Kafka event
```

## Kafka Events

Every order action publishes a JSON event to the `order.events` topic:

```json
{
  "eventId": "uuid",
  "eventType": "ORDER_CREATED",
  "orderId": "uuid",
  "orderNumber": "ORD-20260529-1001",
  "userId": "uuid",
  "status": "CONFIRMED",
  "totalAmount": 149.99,
  "timestamp": "2026-05-29T10:30:00"
}
```

Monitor events live via **Kafka UI** at `http://localhost:8090`.

## Order State Machine

```
PENDING ──► CONFIRMED ──► PROCESSING ──► SHIPPED ──► DELIVERED
    │             │              │                         │
    └─────────────┴──────────────┘                         ▼
                 CANCELLED                             REFUNDED
```

## Project Structure

```
src/main/java/com/ecommerce/
├── config/          # Security, Redis, Kafka, Swagger config
├── controller/      # REST controllers
├── dto/             # Request/Response records
│   ├── request/
│   └── response/
├── exception/       # GlobalExceptionHandler + custom exceptions
├── kafka/           # OrderEventProducer + OrderEventConsumer
├── model/           # JPA entities
├── repository/      # Spring Data JPA repositories
├── security/        # JWT provider, filter, UserDetailsService
└── service/         # Business logic layer
src/main/resources/
└── db/migration/    # Flyway SQL migrations
```

## Running Tests

```bash
./mvnw test -Dspring.profiles.active=test
```

Tests use H2 in-memory database and embedded Kafka broker.

## License

MIT
