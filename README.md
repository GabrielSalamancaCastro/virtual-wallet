# virtual-wallet

Bre-B style virtual wallet: peer-to-peer transfers routed through a centralized
banking layer, with idempotency (Postgres + Redis), transactional outbox, and
clean architecture.

## Stack

- Java 21
- Spring Boot 3.3.x
- PostgreSQL 16 (via Docker Compose)
- Redis 7 (via Docker Compose)
- Flyway, MapStruct, Lombok, Testcontainers

## Run locally

```bash
docker compose up -d
./mvnw spring-boot:run